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
import org.wlw.info.dto.PageResult;
import org.wlw.info.dto.TemplateVersionVO;
import org.wlw.info.dto.VersionGenerateRequest;
import org.wlw.info.service.OperationLogService;
import org.wlw.info.service.TemplateVersionService;

/**
 * 版本管理接口 /api/version
 *
 * <ul>
 *   <li>GET  /list —— 公开</li>
 *   <li>GET  /{id}/snapshot —— 公开（版本快照）</li>
 *   <li>POST /generate —— 机构管理员/监管员专属（生成新版本）</li>
 *   <li>DELETE /{id} —— 机构管理员/监管员专属</li>
 * </ul>
 */
@RestController
@RequestMapping("/api/version")
@RequiredArgsConstructor
public class TemplateVersionController {

    private final TemplateVersionService templateVersionService;
    private final OperationLogService operationLogService;

    /** 分页条件查询（公开） */
    @GetMapping("/list")
    public Result<PageResult<TemplateVersionVO>> list(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) String templateName,
            @RequestParam(required = false) String versionNo) {
        return Result.success(templateVersionService.list(pageNum, pageSize, templateName, versionNo));
    }

    /** 版本快照（公开，含字段配置快照） */
    @GetMapping("/{id}/snapshot")
    public Result<TemplateVersionVO> snapshot(@PathVariable Long id) {
        return Result.success(templateVersionService.snapshot(id));
    }

    /** 生成新版本（机构管理员/监管员专属） */
    @PostMapping("/generate")
    public Result<TemplateVersionVO> generate(@Valid @RequestBody VersionGenerateRequest request) {
        checkInstitutionAdmin();
        String operator = currentUsername();
        TemplateVersionVO vo = templateVersionService.generate(request, operator);
        operationLogService.saveLog(operator, "GENERATE_VERSION", "生成版本(模板ID:" + request.getTemplateId() + ")");
        return Result.success(vo);
    }

    /** 删除（机构管理员/监管员专属） */
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        checkInstitutionAdmin();
        templateVersionService.delete(id);
        operationLogService.saveLog(currentUsername(), "DELETE_VERSION", "删除版本(ID:" + id + ")");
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
