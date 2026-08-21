package com.tumorinsight.ai.service;

import com.tumorinsight.ai.config.MinioConfig;
import com.tumorinsight.ai.config.StorageProperties;
import io.minio.*;
import io.minio.http.Method;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class MinioService {

    private final MinioClient minioClient;
    private final MinioConfig minioConfig;
    private final StorageProperties storageProperties;

    public String uploadFile(MultipartFile file, String prefix) {
        // 开发环境优先使用本地存储
        if ("local".equalsIgnoreCase(storageProperties.getType())) {
            return uploadToLocal(file, prefix);
        }

        try {
            String objectName = prefix + "/" + UUID.randomUUID() + "_" + file.getOriginalFilename();

            boolean found = minioClient.bucketExists(BucketExistsArgs.builder().bucket(minioConfig.getBucketName()).build());
            if (!found) {
                minioClient.makeBucket(MakeBucketArgs.builder().bucket(minioConfig.getBucketName()).build());
            }

            minioClient.putObject(
                    PutObjectArgs.builder()
                            .bucket(minioConfig.getBucketName())
                            .object(objectName)
                            .stream(file.getInputStream(), file.getSize(), -1)
                            .contentType(file.getContentType())
                            .build()
            );

            return objectName;
        } catch (Exception e) {
            log.warn("MinIO 上传失败，尝试降级到本地存储: {}", e.getMessage());
            return uploadToLocal(file, prefix);
        }
    }

    private String uploadToLocal(MultipartFile file, String prefix) {
        try {
            String fileName = UUID.randomUUID() + "_" + StringUtils.cleanPath(file.getOriginalFilename());
            String relativePath = prefix + "/" + fileName;

            Path uploadDir = Paths.get(storageProperties.getLocalPath(), prefix);
            Files.createDirectories(uploadDir);

            Path targetPath = uploadDir.resolve(fileName);
            Files.copy(file.getInputStream(), targetPath, StandardCopyOption.REPLACE_EXISTING);

            log.info("文件已保存到本地: {}", targetPath);
            return relativePath;
        } catch (IOException e) {
            log.error("本地文件存储失败", e);
            throw new RuntimeException("文件上传失败");
        }
    }

    public List<String> uploadFiles(List<MultipartFile> files, String prefix) {
        return files.stream()
                .map(file -> uploadFile(file, prefix))
                .collect(Collectors.toList());
    }

    /**
     * 读取影像的原始字节。
     *
     * <p>给 AI 分析用：预签名 URL 指向 localhost，外部模型服务访问不到，
     * 所以必须把字节读出来自己传。
     */
    public byte[] getObjectBytes(String objectName) {
        if ("local".equalsIgnoreCase(storageProperties.getType())) {
            return readLocalBytes(objectName);
        }

        try (InputStream in = minioClient.getObject(
                GetObjectArgs.builder()
                        .bucket(minioConfig.getBucketName())
                        .object(objectName)
                        .build())) {
            return in.readAllBytes();
        } catch (Exception e) {
            log.warn("从 MinIO 读取失败，尝试本地存储: {}", e.getMessage());
            return readLocalBytes(objectName);
        }
    }

    private byte[] readLocalBytes(String objectName) {
        try {
            return Files.readAllBytes(Paths.get(storageProperties.getLocalPath(), objectName));
        } catch (IOException e) {
            log.error("读取本地影像文件失败: {}", objectName, e);
            throw new RuntimeException("读取影像文件失败: " + objectName);
        }
    }

    public String getPresignedUrl(String objectName) {
        // 本地存储直接返回可访问路径（通过静态资源或 Controller 暴露）
        if ("local".equalsIgnoreCase(storageProperties.getType()) || objectName != null && objectName.contains("/")) {
            // 简单处理：假设前端可以通过 /uploads/ 访问（需额外配置静态资源）
            return "/uploads/" + objectName;
        }

        try {
            return minioClient.getPresignedObjectUrl(
                    GetPresignedObjectUrlArgs.builder()
                            .method(Method.GET)
                            .bucket(minioConfig.getBucketName())
                            .object(objectName)
                            .expiry(1, TimeUnit.HOURS)
                            .build()
            );
        } catch (Exception e) {
            log.error("生成预签名URL失败", e);
            return null;
        }
    }
}
