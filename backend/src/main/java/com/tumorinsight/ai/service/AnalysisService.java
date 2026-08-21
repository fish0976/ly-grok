package com.tumorinsight.ai.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.tumorinsight.ai.entity.AnalysisRecord;
import com.tumorinsight.ai.entity.User;
import com.tumorinsight.ai.repository.AnalysisRecordRepository;
import com.tumorinsight.ai.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

@Service
@RequiredArgsConstructor
@Slf4j
public class AnalysisService {

    private final AnalysisRecordRepository recordRepository;
    private final UserRepository userRepository;
    private final MinioService minioService;
    private final ClaudeVisionService claudeVisionService;
    private final ObjectMapper objectMapper;

    @Transactional
    public AnalysisRecord createAnalysisRecord(User user, List<MultipartFile> files, String patientId, String imageType) {
        if (files == null || files.isEmpty()) {
            throw new RuntimeException("至少需要上传一张影像");
        }

        List<String> objectNames = minioService.uploadFiles(files, "analysis/" + user.getId());
        String firstOriginalName = files.get(0).getOriginalFilename();

        try {
            AnalysisRecord record = AnalysisRecord.builder()
                    .user(user)
                    .patientId(patientId)
                    .imageType(imageType)
                    .originalFilename(firstOriginalName)
                    .imageObjectNames(objectMapper.writeValueAsString(objectNames))
                    .status("PROCESSING")
                    .build();

            AnalysisRecord saved = recordRepository.save(record);

            // 异步执行 AI 分析
            processAiAnalysisAsync(saved.getId());

            return saved;
        } catch (Exception e) {
            throw new RuntimeException("创建分析记录失败: " + e.getMessage());
        }
    }

    @Async("analysisTaskExecutor")
    public CompletableFuture<Void> processAiAnalysisAsync(Long recordId) {
        AnalysisRecord record = recordRepository.findById(recordId).orElseThrow();

        try {
            // 支持多张图片
            List<String> objectNames = objectMapper.readValue(
                record.getImageObjectNames() != null ? record.getImageObjectNames() : "[]", 
                new com.fasterxml.jackson.core.type.TypeReference<List<String>>() {}
            );

            // 把图片字节读出来交给 Claude（不能传 localhost 的预签名 URL，模型服务访问不到）
            List<ClaudeVisionService.ImagePart> images = objectNames.stream()
                    .map(name -> new ClaudeVisionService.ImagePart(
                            minioService.getObjectBytes(name),
                            ClaudeVisionService.mediaTypeOf(name)))
                    .collect(Collectors.toList());

            Map<String, Object> aiResult = claudeVisionService.analyzeImages(images, record.getImageType());

            // 填充结构化字段
            record.setTumorLocation((String) aiResult.get("tumorLocation"));
            record.setTumorSize((String) aiResult.get("tumorSize"));
            record.setMorphology((String) aiResult.get("morphology"));
            record.setMalignancyProbability(((Number) aiResult.getOrDefault("malignancyProbability", 0)).doubleValue());
            record.setSuggestion((String) aiResult.get("suggestion"));
            record.setAiRawResponse(objectMapper.writeValueAsString(aiResult));
            record.setStatus("COMPLETED");
            record.setCompletedAt(LocalDateTime.now());

        } catch (Exception e) {
            log.error("AI 分析失败, recordId={}", recordId, e);
            record.setStatus("FAILED");
            record.setErrorMessage(e.getMessage());
        }

        recordRepository.save(record);
        return CompletableFuture.completedFuture(null);
    }

    public List<AnalysisRecord> getUserRecords(User user) {
        return recordRepository.findByUserOrderByCreatedAtDesc(user, 
            PageRequest.of(0, 100)).getContent();
    }

    public AnalysisRecord getRecordById(Long id, User user) {
        AnalysisRecord record = recordRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("分析记录不存在"));
        
        if (!record.getUser().getId().equals(user.getId())) {
            throw new RuntimeException("无权访问该记录");
        }
        return record;
    }

    public void deleteRecord(Long id, User user) {
        AnalysisRecord record = getRecordById(id, user);
        recordRepository.delete(record);
        // TODO: 可选 - 同时删除 MinIO 中的文件
    }

    public Object getUserStats(User user) {
        long total = recordRepository.countByUser(user);
        long completed = recordRepository.findByUserOrderByCreatedAtDesc(user, 
            PageRequest.of(0, 1000)).getContent()
            .stream().filter(r -> "COMPLETED".equals(r.getStatus())).count();

        return java.util.Map.of(
            "totalAnalyses", total,
            "completedAnalyses", completed,
            "pendingAnalyses", total - completed
        );
    }

    public List<String> getPresignedImageUrls(Long recordId, User user) {
        AnalysisRecord record = getRecordById(recordId, user);

        try {
            List<String> objectNames = objectMapper.readValue(
                record.getImageObjectNames() != null ? record.getImageObjectNames() : "[]",
                new com.fasterxml.jackson.core.type.TypeReference<List<String>>() {}
            );

            return objectNames.stream()
                    .map(minioService::getPresignedUrl)
                    .collect(Collectors.toList());
        } catch (Exception e) {
            log.error("获取图片预签名地址失败", e);
            return List.of();
        }
    }
}
