package com.tumorinsight.ai.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * Claude (Anthropic) 影像分析配置
 */
@Data
@Component
@ConfigurationProperties(prefix = "tumor-insight.claude")
public class ClaudeProperties {

    /** API Key，来自环境变量 ANTHROPIC_API_KEY */
    private String apiKey;

    /** 模型 ID。不要加日期后缀，就是这个字符串 */
    private String model = "claude-opus-5";

    /**
     * 单次响应的 token 上限。
     * Opus 5 默认开启自适应思考，思考也算在这里面，所以别设太小。
     */
    private long maxTokens = 16000;

    /** 思考深度：low / medium / high / xhigh / max。医学影像建议 high 起步 */
    private String effort = "high";
}
