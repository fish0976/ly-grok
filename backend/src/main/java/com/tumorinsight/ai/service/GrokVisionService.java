package com.tumorinsight.ai.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tumorinsight.ai.config.GrokProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Grok Vision 服务 - 调用 xAI Grok 多模态模型进行肿瘤影像分析。
 *
 * <p>默认不启用：影像分析已切换到 {@link ClaudeVisionService}（Claude Opus 5）。
 * 想切回 Grok，把 tumor-insight.grok.enabled 设为 true，
 * 并把 AnalysisService 里注入的服务换回来。
 */
@Service
@RequiredArgsConstructor
@Slf4j
@ConditionalOnProperty(prefix = "tumor-insight.grok", name = "enabled", havingValue = "true")
public class GrokVisionService {

    private final WebClient grokWebClient;
    private final GrokProperties grokProperties;
    private final ObjectMapper objectMapper;

    private static final String VISION_SYSTEM_PROMPT = """
        你是一位经验极其丰富的肿瘤影像学专家和病理学家。
        请仔细分析用户提供的医学影像（CT、MRI或病理切片），并严格按照以下 JSON 格式返回结构化结果，不要添加任何额外解释：

        {
          "tumorLocation": "肿瘤具体位置（如右肺上叶、肝左叶等）",
          "tumorSize": "肿瘤最大直径（如 3.2cm）",
          "morphology": "肿瘤形态描述（边界、密度、强化方式等）",
          "malignancyProbability": 0.87,
          "suggestion": "详细的临床建议（是否需要活检、手术、随访等）"
        }

        malignancyProbability 必须是 0~1 之间的小数。
        如果图像质量差或无法判断，请在 suggestion 中说明。
        """;

    /**
     * 调用 Grok Vision 进行肿瘤分析（支持单张或多张图片）
     */
    public Map<String, Object> analyzeImagesWithUrls(List<String> imageUrls, String imageType) {
        String prompt = String.format("以下是%d张%s影像，请综合分析肿瘤情况。", imageUrls.size(), imageType);

        Map<String, Object> request = buildMultiImageVisionRequest(prompt, imageUrls);

        try {
            String response = grokWebClient.post()
                    .uri("/chat/completions")
                    .contentType(MediaType.APPLICATION_JSON)
                    .bodyValue(request)
                    .retrieve()
                    .bodyToMono(String.class)
                    .block();

            return parseStructuredResult(response);
        } catch (Exception e) {
            log.error("Grok Vision 调用失败", e);
            throw new RuntimeException("AI 影像分析失败: " + e.getMessage());
        }
    }

    // 兼容旧的单图调用
    public Map<String, Object> analyzeImageWithUrl(String imageUrl, String imageType) {
        return analyzeImagesWithUrls(List.of(imageUrl), imageType);
    }

    private Map<String, Object> buildVisionRequest(String textPrompt, String imageUrl) {
        return buildMultiImageVisionRequest(textPrompt, List.of(imageUrl));
    }

    private Map<String, Object> buildMultiImageVisionRequest(String textPrompt, List<String> imageUrls) {
        List<Map<String, Object>> content = new java.util.ArrayList<>();
        content.add(Map.of("type", "text", "text", textPrompt));

        for (String url : imageUrls) {
            content.add(Map.of(
                "type", "image_url",
                "image_url", Map.of("url", url)
            ));
        }

        return Map.of(
            "model", grokProperties.getVisionModel(),
            "messages", List.of(
                Map.of("role", "system", "content", VISION_SYSTEM_PROMPT),
                Map.of("role", "user", "content", content)
            ),
            "max_tokens", 2000,
            "temperature", 0.3
        );
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> parseStructuredResult(String response) {
        try {
            JsonNode root = objectMapper.readTree(response);
            String content = root.path("choices").get(0).path("message").path("content").asText().trim();

            // 尝试提取 JSON
            int start = content.indexOf("{");
            int end = content.lastIndexOf("}") + 1;
            if (start >= 0 && end > start) {
                String jsonStr = content.substring(start, end);
                return objectMapper.readValue(jsonStr, Map.class);
            }
            // 如果 Grok 没返回标准 JSON，就包装一下
            return Map.of(
                "tumorLocation", "无法识别",
                "tumorSize", "N/A",
                "morphology", content.length() > 200 ? content.substring(0, 200) + "..." : content,
                "malignancyProbability", 0.5,
                "suggestion", "AI 返回内容无法结构化解析，请人工复核。"
            );
        } catch (Exception e) {
            log.error("解析 Grok 返回结果失败", e);
            return Map.of("error", "AI 返回结果解析失败", "raw", response);
        }
    }
}
