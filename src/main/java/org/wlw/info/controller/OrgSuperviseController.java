package org.wlw.info.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.wlw.info.common.BusinessException;
import org.wlw.info.common.LoginUser;
import org.wlw.info.common.Result;
import org.wlw.info.common.UserContext;
import org.wlw.info.dto.OrgDetailVO;
import org.wlw.info.dto.OrgSuperviseVO;
import org.wlw.info.dto.PageResult;
import org.wlw.info.dto.SuperviseCreateRequest;
import org.wlw.info.dto.SuperviseTimelineEventVO;
import org.wlw.info.service.OperationLogService;
import org.wlw.info.service.OrgSuperviseService;

import java.util.List;

/**
 * 监管督办接口（/api/supervise）
 *
 * <p>鉴权：/api/supervise/** 已加入 JwtAuthInterceptor（游客 401）。
 * <ul>
 *   <li>POST /create —— 仅监管员（REGULATOR）</li>
 *   <li>POST /receive、/finish —— 仅机构管理员（INSTITUTION_ADMIN），且限本机构</li>
 *   <li>GET /list、/org/detail、/timeline —— 登录即可（机构管理员在 Service 层限本机构）</li>
 * </ul>
 */
@RestController
@RequestMapping("/api/supervise")
@RequiredArgsConstructor
public class OrgSuperviseController {

    private final OrgSuperviseService orgSuperviseService;
    private final OperationLogService operationLogService;

    /** 发起督办（监管员） */
    @PostMapping("/create")
    public Result<OrgSuperviseVO> create(@RequestBody @Valid SuperviseCreateRequest request) {
        requireSupervisor();
        OrgSuperviseVO vo = orgSuperviseService.create(request);
        operationLogService.saveLog(currentUsername(), "SUPERVISE_CREATE",
                "发起督办(机构:" + vo.getOrgName() + ",单号:" + vo.getId() + ")");
        return Result.success(vo);
    }

    /** 督办单分页（监管员全量 / 机构管理员本机构） */
    @GetMapping("/list")
    public Result<PageResult<OrgSuperviseVO>> list(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) String orgName,
            @RequestParam(required = false) Long orgId) {
        requireLogin();
        return Result.success(orgSuperviseService.list(pageNum, pageSize, status, orgName, orgId));
    }

    /** 机构注册全量信息 + 最后披露时间 */
    @GetMapping("/org/detail/{orgId}")
    public Result<OrgDetailVO> orgDetail(@PathVariable Long orgId) {
        requireLogin();
        return Result.success(orgSuperviseService.orgDetail(orgId));
    }

    /** 机构管理员点「收到」 */
    @PostMapping("/receive/{id}")
    public Result<Void> receive(@PathVariable Long id) {
        requireInstitutionAdmin();
        orgSuperviseService.receive(id);
        operationLogService.saveLog(currentUsername(), "SUPERVISE_RECEIVE", "接收督办单(ID:" + id + ")");
        return Result.success();
    }

    /** 机构管理员点「完成」 */
    @PostMapping("/finish/{id}")
    public Result<Void> finish(@PathVariable Long id) {
        requireInstitutionAdmin();
        orgSuperviseService.finish(id);
        operationLogService.saveLog(currentUsername(), "SUPERVISE_FINISH", "完成督办单(ID:" + id + ")");
        return Result.success();
    }

    /** 督办处理轨迹 */
    @GetMapping("/timeline/{id}")
    public Result<List<SuperviseTimelineEventVO>> timeline(@PathVariable Long id) {
        requireLogin();
        return Result.success(orgSuperviseService.timeline(id));
    }

    // ==================== 鉴权辅助 ====================

    private void requireLogin() {
        if (UserContext.get() == null) {
            throw new BusinessException(401, "未登录或登录已过期");
        }
    }

    private void requireSupervisor() {
        LoginUser loginUser = UserContext.get();
        if (loginUser == null) {
            throw new BusinessException(401, "未登录或登录已过期");
        }
        if (!"REGULATOR".equals(loginUser.getRole())) {
            throw new BusinessException(403, "无权限操作，仅监管员可发起督办");
        }
    }

    private void requireInstitutionAdmin() {
        LoginUser loginUser = UserContext.get();
        if (loginUser == null) {
            throw new BusinessException(401, "未登录或登录已过期");
        }
        if (!"INSTITUTION_ADMIN".equals(loginUser.getRole())) {
            throw new BusinessException(403, "无权限操作，仅机构管理员可处理督办");
        }
    }

    private String currentUsername() {
        LoginUser loginUser = UserContext.get();
        return loginUser != null ? loginUser.getUsername() : "unknown";
    }
}
