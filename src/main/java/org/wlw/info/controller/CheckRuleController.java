package org.wlw.info.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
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
import org.wlw.info.dto.CheckExecuteRequest;
import org.wlw.info.dto.CheckRuleVO;
import org.wlw.info.dto.PageResult;
import org.wlw.info.entity.SysInstitution;
import org.wlw.info.service.CheckRuleService;
import org.wlw.info.service.OperationLogService;

import java.util.List;

/**
 * 规则配置（合规检查结果）接口 /api/check
 *
 * <ul>
 *   <li>GET  /list —— 公开（登录态可看，游客仅看不可改）</li>
 *   <li>GET  /{id} —— 公开</li>
 *   <li>GET  /institutions —— 公开（下拉数据源）</li>
 *   <li>POST /execute —— 机构管理员/监管员专属（执行检查并保存）</li>
 *   <li>DELETE /{id} —— 机构管理员/监管员专属</li>
 * </ul>
 */
@RestController
@RequestMapping("/api/check")
@RequiredArgsConstructor
public class CheckRuleController {

    private final CheckRuleService checkRuleService;
    private final OperationLogService operationLogService;

    /** 分页条件查询（公开） */
    @GetMapping("/list")
    public Result<PageResult<CheckRuleVO>> list(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) String templateName,
            @RequestParam(required = false) Long institutionId,
            @RequestParam(required = false) Integer status) {
        return Result.success(checkRuleService.list(pageNum, pageSize, templateName, institutionId, status));
    }

    /** 详情（公开） */
    @GetMapping("/{id}")
    public Result<CheckRuleVO> detail(@PathVariable Long id) {
        return Result.success(checkRuleService.detail(id));
    }

    /** 可检查机构列表（公开） */
    @GetMapping("/institutions")
    public Result<List<SysInstitution>> institutions() {
        return Result.success(checkRuleService.institutions());
    }

    /** 执行合规检查并保存（机构管理员/监管员专属） */
    @PostMapping("/execute")
    public Result<CheckRuleVO> execute(@Valid @RequestBody CheckExecuteRequest request) {
        checkInstitutionAdmin();
        String operator = currentUsername();
        CheckRuleVO vo = checkRuleService.execute(request, operator);
        operationLogService.saveLog(operator, "EXECUTE_CHECK",
                "执行检查(模板ID:" + request.getTemplateId() + ",机构ID:" + request.getInstitutionId() + ")");
        return Result.success(vo);
    }

    /** 删除（机构管理员/监管员专属） */
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        checkInstitutionAdmin();
        checkRuleService.delete(id);
        operationLogService.saveLog(currentUsername(), "DELETE_CHECK", "删除检查记录(ID:" + id + ")");
        return Result.success();
    }

    /** 写操作权限校验：未登录 401；非机构管理员且非监管员 403 */
    private void checkInstitutionAdmin() {
        LoginUser loginUser = UserContext.get();
        if (loginUser == null) {
            throw new BusinessException(401, "未登录或登录已过期");
        }
        String role = loginUser.getRole();
        // 机构管理员(INSTITUTION_ADMIN) 与 监管员(REGULATOR) 均可执行写操作
        if (!"INSTITUTION_ADMIN".equals(role) && !"REGULATOR".equals(role)) {
            throw new BusinessException(403, "无权限操作，仅机构管理员或监管员可操作");
        }
    }

    private String currentUsername() {
        LoginUser loginUser = UserContext.get();
        return loginUser != null ? loginUser.getUsername() : "unknown";
    }
}
