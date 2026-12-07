package org.wlw.info.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.wlw.info.common.BusinessException;
import org.wlw.info.common.LoginUser;
import org.wlw.info.common.Result;
import org.wlw.info.common.UserContext;
import org.wlw.info.dto.ChangePasswordRequest;
import org.wlw.info.dto.LoginRequest;
import org.wlw.info.dto.LoginResponse;
import org.wlw.info.dto.UserInfo;
import org.wlw.info.entity.SysInstitution;
import org.wlw.info.entity.SysUser;
import org.wlw.info.mapper.InstitutionMapper;
import org.wlw.info.service.OperationLogService;
import org.wlw.info.service.UserService;
import org.wlw.info.util.JwtUtil;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final UserService userService;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final InstitutionMapper institutionMapper;
    private final OperationLogService operationLogService;

    @PostMapping("/login")
    public Result<LoginResponse> login(@RequestBody @Valid LoginRequest request) {
        // 先校验验证码（无状态：captchaId 对应服务端内存中的一次有效验证码）
        if (!CaptchaController.verifyAndRemove(request.getCaptchaId(), request.getCaptcha())) {
            throw new BusinessException(400, "验证码错误或已过期，请刷新验证码");
        }

        SysUser user = userService.findByUsername(request.getUsername());
        if (user == null) {
            throw new BusinessException(401, "账号或密码错误");
        }
        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new BusinessException(401, "账号或密码错误");
        }
        if (user.getStatus() == null || user.getStatus() != 1) {
            throw new BusinessException(403, "账号已被禁用");
        }

        String token = jwtUtil.generate(user.getUsername(), user.getRole(), user.getInstitutionId());

        UserInfo userInfo = UserInfo.builder()
                .username(user.getUsername())
                .role(user.getRole())
                .institutionId(user.getInstitutionId())
                .institution(resolveInstitutionName(user.getInstitutionId()))
                .build();

        // 验证码在 verifyAndRemove 中已作废，无需再清理 Session

        operationLogService.saveLog(user.getUsername(), "LOGIN", "登录成功");

        return Result.success("登录成功", new LoginResponse(token, userInfo));
    }

    private String resolveInstitutionName(Long institutionId) {
        if (institutionId == null) {
            return "监管总局";
        }
        SysInstitution institution = institutionMapper.selectById(institutionId);
        return institution != null ? institution.getOrgName() : "监管总局";
    }

    @PostMapping("/change-password")
    public Result<Void> changePassword(@RequestBody @Valid ChangePasswordRequest request) {
        LoginUser loginUser = UserContext.get();
        if (loginUser == null) {
            throw new BusinessException(401, "未登录或登录已过期");
        }
        userService.changePassword(loginUser.getUsername(), request);
        operationLogService.saveLog(loginUser.getUsername(), "CHANGE_PWD", "修改密码");
        return Result.success("修改成功", null);
    }
}
