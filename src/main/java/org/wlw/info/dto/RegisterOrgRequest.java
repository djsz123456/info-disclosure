package org.wlw.info.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

/**
 * 机构入驻申请入参
 *
 * <p>统一社会信用代码不由前端提交，审核通过时由系统后台自动生成。</p>
 */
@Data
public class RegisterOrgRequest {

    @NotBlank(message = "机构名称不能为空")
    private String orgName;

    @NotBlank(message = "法人姓名不能为空")
    private String legalPerson;

    @NotBlank(message = "法人身份证号不能为空")
    @Pattern(regexp = "^[1-9]\\d{5}(18|19|20)\\d{2}(0[1-9]|1[0-2])(0[1-9]|[12]\\d|3[01])\\d{3}[\\dXx]$",
            message = "法人身份证号格式错误（18位）")
    private String idCard;

    @NotBlank(message = "联系邮箱不能为空")
    @Email(message = "邮箱格式不正确")
    private String email;

    @NotBlank(message = "邮箱验证码不能为空")
    private String emailCode;

    /** 图形验证码（无状态校验：与 graphCaptchaId 配对使用） */
    @NotBlank(message = "图形验证码不能为空")
    private String graphCode;

    /** 图形验证码凭据，由 /api/auth/captcha 返回 */
    @NotBlank(message = "图形验证码已失效，请刷新后重试")
    private String graphCaptchaId;

    /** 初始密码（可选，为空则审核通过后默认 123456） */
    private String password;
}
