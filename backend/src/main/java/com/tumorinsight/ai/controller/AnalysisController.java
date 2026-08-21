package com.tumorinsight.ai.controller;

import com.tumorinsight.ai.config.RateLimit;
import com.tumorinsight.ai.dto.ApiResponse;
import com.tumorinsight.ai.entity.AnalysisRecord;
import com.tumorinsight.ai.entity.User;
import com.tumorinsight.ai.repository.UserRepository;
import com.tumorinsight.ai.service.AnalysisService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@Tag(name = "影像分析", description = "肿瘤影像 AI 分析相关接口")
@RestController
@RequestMapping("/analysis")
@RequiredArgsConstructor
public class AnalysisController {

    private final AnalysisService analysisService;
    private final UserRepository userRepository;

    @Operation(summary = "上传影像并触发 AI 分析（支持多张图片）")
    @RateLimit(limit = 10, duration = 60)
    @PostMapping("/upload")
    public ResponseEntity<ApiResponse<AnalysisRecord>> uploadAndAnalyze(
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestParam("files") List<MultipartFile> files,
            @RequestParam @NotBlank String patientId,
            @RequestParam(defaultValue = "CT") String imageType) {

        if (files == null || files.isEmpty() || files.stream().anyMatch(MultipartFile::isEmpty)) {
            throw new RuntimeException("请至少上传一张有效的影像文件");
        }

        User user = getCurrentUser(userDetails);
        AnalysisRecord record = analysisService.createAnalysisRecord(user, files, patientId, imageType);
        return ResponseEntity.ok(ApiResponse.success("分析任务已提交，正在后台处理（支持多张图片）", record));
    }

    @Operation(summary = "获取当前用户的分析历史")
    @GetMapping("/records")
    public ResponseEntity<ApiResponse<List<AnalysisRecord>>> getRecords(
            @AuthenticationPrincipal UserDetails userDetails) {

        User user = getCurrentUser(userDetails);
        List<AnalysisRecord> records = analysisService.getUserRecords(user);
        return ResponseEntity.ok(ApiResponse.success(records));
    }

    @Operation(summary = "获取单条分析记录详情")
    @GetMapping("/records/{id}")
    public ResponseEntity<ApiResponse<AnalysisRecord>> getRecord(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable Long id) {

        User user = getCurrentUser(userDetails);
        AnalysisRecord record = analysisService.getRecordById(id, user);
        return ResponseEntity.ok(ApiResponse.success(record));
    }

    @Operation(summary = "删除分析记录")
    @DeleteMapping("/records/{id}")
    public ResponseEntity<ApiResponse<String>> deleteRecord(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable Long id) {

        User user = getCurrentUser(userDetails);
        analysisService.deleteRecord(id, user);
        return ResponseEntity.ok(ApiResponse.success("删除成功", "ok"));
    }

    @Operation(summary = "获取用户分析统计数据（用于仪表盘）")
    @GetMapping("/stats")
    public ResponseEntity<ApiResponse<Object>> getStats(
            @AuthenticationPrincipal UserDetails userDetails) {

        User user = getCurrentUser(userDetails);
        return ResponseEntity.ok(ApiResponse.success(analysisService.getUserStats(user)));
    }

    @Operation(summary = "获取某条记录的原始影像预签名地址（用于前端预览）")
    @GetMapping("/records/{id}/images")
    public ResponseEntity<ApiResponse<List<String>>> getRecordImages(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable Long id) {

        User user = getCurrentUser(userDetails);
        List<String> urls = analysisService.getPresignedImageUrls(id, user);
        return ResponseEntity.ok(ApiResponse.success(urls));
    }

    private User getCurrentUser(UserDetails userDetails) {
        return userRepository.findByEmail(userDetails.getUsername())
                .orElseThrow(() -> new RuntimeException("用户不存在"));
    }
}
