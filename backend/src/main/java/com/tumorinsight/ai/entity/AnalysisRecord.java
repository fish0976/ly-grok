package com.tumorinsight.ai.entity;

import jakarta.persistence.*;
import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;

@Entity
@Table(name = "analysis_records")
@EntityListeners(AuditingEntityListener.class)
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AnalysisRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(nullable = false, length = 100)
    private String patientId;           // 患者编号（脱敏）

    @Column(length = 50)
    private String imageType;           // CT / MRI / PATHOLOGY

    @Column(length = 200)
    private String originalFilename;    // 主文件名（兼容旧数据）

    @Lob
    @Column(columnDefinition = "TEXT")
    private String imageObjectNames;    // JSON数组：支持多张图片 ["path1.jpg", "path2.jpg"]

    @Column(length = 1000)
    private String minioUrl;            // 兼容字段（第一张图片的URL）

    @Lob
    @Column(columnDefinition = "LONGTEXT")
    private String aiRawResponse;       // Grok 返回的原始 JSON

    // 结构化结果
    @Column(length = 100)
    private String tumorLocation;       // 肿瘤位置

    @Column(length = 50)
    private String tumorSize;           // 肿瘤大小

    @Column(length = 500)
    private String morphology;          // 形态描述

    @Column
    private Double malignancyProbability; // 恶性概率 (0-1)

    @Column(length = 1000)
    private String suggestion;          // AI 建议

    @Column(length = 30)
    @Builder.Default
    private String status = "PENDING";  // PENDING / PROCESSING / COMPLETED / FAILED

    @Column(length = 500)
    private String errorMessage;

    @CreatedDate
    @Column(updatable = false)
    private LocalDateTime createdAt;

    private LocalDateTime completedAt;
}
