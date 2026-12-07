package org.wlw.info.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class LoginRequest {

    @NotBlank(message = "账号不能为空")
    private String username;

    @NotBlank(message = "密码不能为空")
    private String password;

    @NotBlank(message = "验证码不能为空")
    private String captcha;

    /** 验证码凭据（无状态校验用，由 /api/auth/captcha 返回） */
    @NotBlank(message = "验证码已失效，请刷新后重试")
    private String captchaId;
}
