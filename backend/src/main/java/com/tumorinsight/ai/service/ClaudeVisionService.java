package com.tumorinsight.ai.service;

import com.anthropic.client.AnthropicClient;
import com.anthropic.models.messages.Base64ImageSource;
import com.anthropic.models.messages.ContentBlockParam;
import com.anthropic.models.messages.ImageBlockParam;
import com.anthropic.models.messages.Message;
import com.anthropic.models.messages.MessageCreateParams;
import com.anthropic.models.messages.OutputConfig;
import com.anthropic.models.messages.RefusalStopDetails;
import com.anthropic.models.messages.StopReason;
import com.anthropic.models.messages.TextBlock;
import com.anthropic.models.messages.TextBlockParam;
import com.anthropic.models.messages.ThinkingConfigAdaptive;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tumorinsight.ai.config.ClaudeProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Claude Vision 服务 —— 调用 Anthropic Claude Opus 5 做肿瘤影像分析。
 *
 * <p>和之前的 Grok 版本有两点关键差别：
 * <ul>
 *   <li>图片走 <b>base64</b> 而不是 URL。MinIO 的预签名地址指向 localhost，
 *       Anthropic 的服务器根本访问不到，只能把图片字节直接传过去。</li>
 *   <li>不发 temperature。Opus 5 已经移除该参数，发了会直接 400。</li>
 * </ul>
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class ClaudeVisionService {

    private final AnthropicClient anthropicClient;
    private final ClaudeProperties claudeProperties;
    private final ObjectMapper objectMapper;

    /** 一张待分析的影像：原始字节 + MIME 类型 */
    public record ImagePart(byte[] data, String mediaType) {}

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
     * 调用 Claude 进行肿瘤分析（支持单张或多张图片）
     */
    public Map<String, Object> analyzeImages(List<ImagePart> images, String imageType) {
        if (images == null || images.isEmpty()) {
            throw new IllegalArgumentException("至少需要一张影像");
        }

        String prompt = String.format("以下是%d张%s影像，请综合分析肿瘤情况。", images.size(), imageType);

        // 图片在前、问题在后，是官方推荐的多图排列方式
        List<ContentBlockParam> content = new ArrayList<>();
        for (ImagePart image : images) {
            content.add(ContentBlockParam.ofImage(ImageBlockParam.builder()
                    .source(Base64ImageSource.builder()
                            .mediaType(toMediaType(image.mediaType()))
                            .data(Base64.getEncoder().encodeToString(image.data()))
                            .build())
                    .build()));
        }
        content.add(ContentBlockParam.ofText(TextBlockParam.builder().text(prompt).build()));

        MessageCreateParams params = MessageCreateParams.builder()
                .model(claudeProperties.getModel())
                .maxTokens(claudeProperties.getMaxTokens())
                .system(VISION_SYSTEM_PROMPT)
                .thinking(ThinkingConfigAdaptive.builder().build())
                .outputConfig(OutputConfig.builder().effort(toEffort(claudeProperties.getEffort())).build())
                .addUserMessageOfBlockParams(content)
                .build();

        try {
            Message response = anthropicClient.messages().create(params);

            // 安全策略拒答时是 HTTP 200，必须先看 stopReason 再读 content
            boolean refused = response.stopReason().map(StopReason.REFUSAL::equals).orElse(false);
            if (refused) {
                String why = response.stopDetails()
                        .flatMap(RefusalStopDetails::explanation)
                        .orElse("模型基于安全策略拒绝了本次请求");
                log.warn("Claude 拒绝分析该影像: {}", why);
                throw new RuntimeException("AI 拒绝分析该影像: " + why);
            }

            String text = response.content().stream()
                    .flatMap(block -> block.text().stream())
                    .map(TextBlock::text)
                    .collect(Collectors.joining("\n"))
                    .trim();

            log.debug("Claude 用量: 输入 {} tokens, 输出 {} tokens",
                    response.usage().inputTokens(), response.usage().outputTokens());

            return parseStructuredResult(text);
        } catch (RuntimeException e) {
            log.error("Claude Vision 调用失败", e);
            throw new RuntimeException("AI 影像分析失败: " + e.getMessage(), e);
        }
    }

    /**
     * 根据文件名猜 MIME 类型。
     * 注意：Claude 只认 jpeg/png/gif/webp，DICOM(.dcm) 必须先转成 PNG 才能送进来。
     */
    public static String mediaTypeOf(String objectName) {
        String lower = objectName == null ? "" : objectName.toLowerCase();
        if (lower.endsWith(".png")) {
            return "image/png";
        }
        if (lower.endsWith(".gif")) {
            return "image/gif";
        }
        if (lower.endsWith(".webp")) {
            return "image/webp";
        }
        if (lower.endsWith(".dcm")) {
            throw new IllegalArgumentException(
                    "Claude 不支持 DICOM(.dcm) 格式，请先转换为 PNG/JPEG 再上传: " + objectName);
        }
        return "image/jpeg";
    }

    private Base64ImageSource.MediaType toMediaType(String mediaType) {
        if (mediaType == null) {
            return Base64ImageSource.MediaType.IMAGE_JPEG;
        }
        return switch (mediaType.toLowerCase()) {
            case "image/png" -> Base64ImageSource.MediaType.IMAGE_PNG;
            case "image/gif" -> Base64ImageSource.MediaType.IMAGE_GIF;
            case "image/webp" -> Base64ImageSource.MediaType.IMAGE_WEBP;
            default -> Base64ImageSource.MediaType.IMAGE_JPEG;
        };
    }

    private OutputConfig.Effort toEffort(String effort) {
        String value = effort == null ? "high" : effort.toLowerCase();
        return switch (value) {
            case "low" -> OutputConfig.Effort.LOW;
            case "medium" -> OutputConfig.Effort.MEDIUM;
            case "xhigh" -> OutputConfig.Effort.XHIGH;
            case "max" -> OutputConfig.Effort.MAX;
            default -> OutputConfig.Effort.HIGH;
        };
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> parseStructuredResult(String content) {
        try {
            int start = content.indexOf("{");
            int end = content.lastIndexOf("}") + 1;
            if (start >= 0 && end > start) {
                return objectMapper.readValue(content.substring(start, end), Map.class);
            }
            // 没返回标准 JSON 就包装一下，别让上游拿到 null
            return Map.of(
                "tumorLocation", "无法识别",
                "tumorSize", "N/A",
                "morphology", content.length() > 200 ? content.substring(0, 200) + "..." : content,
                "malignancyProbability", 0.5,
                "suggestion", "AI 返回内容无法结构化解析，请人工复核。"
            );
        } catch (Exception e) {
            log.error("解析 Claude 返回结果失败", e);
            return Map.of("error", "AI 返回结果解析失败", "raw", content);
        }
    }
}
