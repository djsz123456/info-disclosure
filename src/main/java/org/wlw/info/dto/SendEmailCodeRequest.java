package org.wlw.info.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 发送邮箱验证码入参（需先校验图形验证码）
 */
@Data
public class SendEmailCodeRequest {

    @NotBlank(message = "邮箱不能为空")
    @Email(message = "邮箱格式不正确")
    private String email;

    @NotBlank(message = "图形验证码不能为空")
    private String graphCode;

    /** 图形验证码凭据，由 /api/auth/captcha 返回 */
    @NotBlank(message = "图形验证码已失效，请刷新后重试")
    private String graphCaptchaId;
}
