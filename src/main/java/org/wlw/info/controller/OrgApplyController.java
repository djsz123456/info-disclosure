package org.wlw.info.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.wlw.info.common.BusinessException;
import org.wlw.info.common.Result;
import org.wlw.info.dto.RegisterOrgRequest;
import org.wlw.info.dto.SendEmailCodeRequest;
import org.wlw.info.service.OrgApplyService;

import java.util.HashMap;
import java.util.Map;

/**
 * 机构入驻申请接口（/api/apply，公开，游客可访问）
 *
 * <ul>
 *   <li>POST /send-email-code —— 发送邮箱验证码（6位，5分钟有效；需先校验图形验证码）</li>
 *   <li>POST /register —— 提交入驻申请（校验图形验证码 + 邮箱验证码 + 表单；不含信用代码）</li>
 * </ul>
 */
@RestController
@RequestMapping("/api/apply")
@RequiredArgsConstructor
public class OrgApplyController {

    private final OrgApplyService orgApplyService;

    /** 发送邮箱验证码（Mock：返回验证码便于测试；校验图形码不消耗） */
    @PostMapping("/send-email-code")
    public Result<Map<String, String>> sendEmailCode(@Valid @RequestBody SendEmailCodeRequest request) {
        if (!CaptchaController.verify(request.getGraphCaptchaId(), request.getGraphCode())) {
            throw new BusinessException(400, "图形验证码错误或已过期");
        }
        String code = orgApplyService.sendEmailCode(request.getEmail());
        Map<String, String> data = new HashMap<>();
        data.put("code", code);
        return Result.success("验证码已发送", data);
    }

    /** 提交入驻申请（校验图形验证码并消耗） */
    @PostMapping("/register")
    public Result<Void> register(@Valid @RequestBody RegisterOrgRequest request) {
        if (!CaptchaController.verifyAndRemove(request.getGraphCaptchaId(), request.getGraphCode())) {
            throw new BusinessException(400, "图形验证码错误或已过期，请刷新后重试");
        }
        orgApplyService.registerOrg(request);
        return Result.success("提交成功，等待监管员审核", null);
    }
}
