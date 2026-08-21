package com.tumorinsight.ai.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;
import org.springframework.util.unit.DataSize;

@Data
@Component
@ConfigurationProperties(prefix = "tumor-insight.grok")
public class GrokProperties {
    /** 是否启用 Grok。默认 false —— 影像分析已切换到 Claude */
    private boolean enabled = false;

    private String apiKey;
    private String baseUrl = "https://api.x.ai/v1";
    private String visionModel = "grok-2-vision-1212";

    /**
     * 上传图片的最大大小
     * 支持写法：10MB、1GB、10485760（字节）
     */
    private DataSize maxImageSize = DataSize.ofMegabytes(10);
}
