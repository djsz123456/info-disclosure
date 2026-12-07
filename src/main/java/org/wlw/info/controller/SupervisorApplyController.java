package org.wlw.info.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.wlw.info.common.BusinessException;
import org.wlw.info.common.LoginUser;
import org.wlw.info.common.Result;
import org.wlw.info.common.UserContext;
import org.wlw.info.dto.ApplyApproveRequest;
import org.wlw.info.dto.ApplyRejectRequest;
import org.wlw.info.dto.ApproveResultVO;
import org.wlw.info.dto.OrgApplyVO;
import org.wlw.info.dto.PageResult;
import org.wlw.info.service.OperationLogService;
import org.wlw.info.service.OrgApplyService;

/**
 * 监管员审核入驻申请接口（/api/supervisor/apply，需 JWT + 监管员角色）
 *
 * <p>鉴权：/api/supervisor/** 已加入 JwtAuthInterceptor（未登录 401）；
 * 本类所有方法仅监管员（REGULATOR）可调用，否则 403。</p>
 */
@RestController
@RequestMapping("/api/supervisor/apply")
@RequiredArgsConstructor
public class SupervisorApplyController {

    private final OrgApplyService orgApplyService;
    private final OperationLogService operationLogService;

    /** 分页查询入驻申请（状态筛选） */
    @GetMapping("/list")
    public Result<PageResult<OrgApplyVO>> list(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) Integer status) {
        checkSupervisor();
        return Result.success(orgApplyService.list(pageNum, pageSize, status));
    }

    /** 审核通过：自动建机构 + 建机构管理员账号 */
    @PostMapping("/approve")
    public Result<ApproveResultVO> approve(@RequestBody @Valid ApplyApproveRequest request) {
        checkSupervisor();
        ApproveResultVO vo = orgApplyService.approve(request.getApplyId());
        operationLogService.saveLog(currentUsername(), "APPROVE_ORG", "通过入驻申请:" + vo.getOrgName());
        return Result.success(vo);
    }

    /** 审核拒绝 */
    @PostMapping("/reject")
    public Result<Void> reject(@RequestBody @Valid ApplyRejectRequest request) {
        checkSupervisor();
        orgApplyService.reject(request.getApplyId(), request.getReason());
        operationLogService.saveLog(currentUsername(), "REJECT_ORG", "拒绝入驻申请(ID:" + request.getApplyId() + ")");
        return Result.success();
    }

    /** 权限校验：仅监管员（REGULATOR）可审核，否则 403 */
    private void checkSupervisor() {
        LoginUser loginUser = UserContext.get();
        if (loginUser == null) {
            throw new BusinessException(401, "未登录或登录已过期");
        }
        if (!"REGULATOR".equals(loginUser.getRole())) {
            throw new BusinessException(403, "无权限操作，仅监管员可审核入驻申请");
        }
    }

    private String currentUsername() {
        LoginUser loginUser = UserContext.get();
        return loginUser != null ? loginUser.getUsername() : "unknown";
    }
}
