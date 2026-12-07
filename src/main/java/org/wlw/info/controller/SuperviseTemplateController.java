package org.wlw.info.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.wlw.info.common.BusinessException;
import org.wlw.info.common.LoginUser;
import org.wlw.info.common.Result;
import org.wlw.info.common.UserContext;
import org.wlw.info.dto.PageResult;
import org.wlw.info.dto.SuperviseTemplateDTO;
import org.wlw.info.dto.SuperviseTemplateVO;
import org.wlw.info.service.OperationLogService;
import org.wlw.info.service.SuperviseTemplateService;

/**
 * 模板定义接口（/api/supervise/template）
 *
 * <ul>
 *   <li>GET  /list —— 公开（登录即可看，游客仅看不可改）</li>
 *   <li>GET  /{id} —— 公开（含字段明细）</li>
 *   <li>POST /add —— 机构管理员/监管员专属</li>
 *   <li>PUT  /update —— 机构管理员/监管员专属</li>
 *   <li>DELETE /{id} —— 机构管理员/监管员专属</li>
 *   <li>PATCH /{id}/status —— 机构管理员/监管员专属</li>
 * </ul>
 */
@RestController
@RequestMapping("/api/supervise/template")
@RequiredArgsConstructor
public class SuperviseTemplateController {

    private final SuperviseTemplateService superviseTemplateService;
    private final OperationLogService operationLogService;

    /** 分页条件查询（公开） */
    @GetMapping("/list")
    public Result<PageResult<SuperviseTemplateVO>> list(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) String name,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) String outputScope) {
        return Result.success(superviseTemplateService.list(pageNum, pageSize, name, status, outputScope));
    }

    /** 详情（公开，含字段明细） */
    @GetMapping("/{id}")
    public Result<SuperviseTemplateVO> detail(@PathVariable Long id) {
        return Result.success(superviseTemplateService.detail(id));
    }

    /** 新增（机构管理员/监管员专属） */
    @PostMapping("/add")
    public Result<Void> add(@Valid @RequestBody SuperviseTemplateDTO dto) {
        checkInstitutionAdmin();
        superviseTemplateService.add(dto);
        operationLogService.saveLog(currentUsername(), "ADD_TEMPLATE", "新增模板:" + dto.getName());
        return Result.success();
    }

    /** 编辑（机构管理员/监管员专属） */
    @PutMapping("/update")
    public Result<Void> update(@Valid @RequestBody SuperviseTemplateDTO dto) {
        checkInstitutionAdmin();
        superviseTemplateService.update(dto);
        operationLogService.saveLog(currentUsername(), "EDIT_TEMPLATE", "编辑模板:" + dto.getName());
        return Result.success();
    }

    /** 删除（机构管理员/监管员专属） */
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        checkInstitutionAdmin();
        superviseTemplateService.delete(id);
        operationLogService.saveLog(currentUsername(), "DELETE_TEMPLATE", "删除模板(ID:" + id + ")");
        return Result.success();
    }

    /** 启用/停用（机构管理员/监管员专属） */
    @PatchMapping("/{id}/status")
    public Result<Void> changeStatus(@PathVariable Long id, @RequestParam Integer status) {
        checkInstitutionAdmin();
        superviseTemplateService.changeStatus(id, status);
        operationLogService.saveLog(currentUsername(), "TEMPLATE_STATUS", "启停模板(ID:" + id + ",状态:" + status + ")");
        return Result.success();
    }

    /**
     * 写操作权限校验：未登录 401；非机构管理员且非监管员 403。
     * 均通过 BusinessException 抛出，由全局异常处理打印 warn 日志（不打 error）。
     */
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
