package com.tumorinsight.ai.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import org.springframework.web.multipart.MultipartFile;

@Data
public class AnalysisUploadRequest {
    @NotBlank
    private String patientId;
    private String imageType = "CT";
    private MultipartFile file;
}
