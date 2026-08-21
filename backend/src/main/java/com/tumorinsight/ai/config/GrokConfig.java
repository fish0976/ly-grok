package com.tumorinsight.ai.config;

import io.netty.channel.ChannelOption;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.reactive.ReactorClientHttpConnector;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.netty.http.client.HttpClient;

import java.time.Duration;

/**
 * 旧的 xAI Grok 接入。默认不启用（影像分析已切到 Claude Opus 5）。
 * 想切回来把 tumor-insight.grok.enabled 设成 true 即可。
 */
@Configuration
@RequiredArgsConstructor
@Slf4j
@ConditionalOnProperty(prefix = "tumor-insight.grok", name = "enabled", havingValue = "true")
public class GrokConfig {

    private final GrokProperties grokProperties;

    @Bean
    public WebClient grokWebClient() {
        if (grokProperties.getApiKey() == null || grokProperties.getApiKey().isBlank()) {
            log.warn("⚠️ XAI_API_KEY 环境变量未设置！Grok Vision 功能将无法使用");
        }

        HttpClient httpClient = HttpClient.create()
                .option(ChannelOption.CONNECT_TIMEOUT_MILLIS, 10000)
                .responseTimeout(Duration.ofMinutes(3));

        return WebClient.builder()
                .baseUrl(grokProperties.getBaseUrl())
                .defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + grokProperties.getApiKey())
                .defaultHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .clientConnector(new ReactorClientHttpConnector(httpClient))
                .build();
    }
}
