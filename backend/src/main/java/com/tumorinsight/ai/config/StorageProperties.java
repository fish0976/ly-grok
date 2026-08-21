package com.tumorinsight.ai.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "tumor-insight.storage")
public class StorageProperties {

    /**
     * 存储类型: local 或 minio
     */
    private String type = "minio";

    /**
     * 本地存储路径（仅当 type=local 时生效）
     */
    private String localPath = "./uploads";
}
