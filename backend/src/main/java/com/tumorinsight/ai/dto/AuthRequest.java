package com.tumorinsight.ai.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AuthRequest {
    @NotBlank(message = "邮箱或用户名不能为空")
    private String emailOrUsername;

    @NotBlank(message = "密码不能为空")
    private String password;
}
