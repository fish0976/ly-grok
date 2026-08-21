package com.tumorinsight.ai.config;

import com.anthropic.client.AnthropicClient;
import com.anthropic.client.okhttp.AnthropicOkHttpClient;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@RequiredArgsConstructor
@Slf4j
public class ClaudeConfig {

    private final ClaudeProperties claudeProperties;

    @Bean
    public AnthropicClient anthropicClient() {
        String apiKey = claudeProperties.getApiKey();

        if (apiKey == null || apiKey.isBlank()) {
            log.warn("⚠️ ANTHROPIC_API_KEY 环境变量未设置！Claude 影像分析会返回 401");
            // 用占位符建客户端，保证应用还能正常启动；真正调用时才会失败
            apiKey = "missing-anthropic-api-key";
        }

        // 超时用 SDK 默认值（10 分钟），影像分析够用
        return AnthropicOkHttpClient.builder()
                .apiKey(apiKey)
                .build();
    }
}
