package org.wlw.info.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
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
import org.wlw.info.dto.InstitutionDTO;
import org.wlw.info.dto.PageResult;
import org.wlw.info.entity.SysInstitution;
import org.wlw.info.service.InstitutionService;

/**
 * 机构管理接口（REST，统一返回 {code, msg, data}）
 *
 * <ul>
 *   <li>列表查询 GET /api/org/list?pageNum=&amp;pageSize=&amp;orgName=</li>
 *   <li>新增 POST /api/org/add</li>
 *   <li>编辑 PUT /api/org/update</li>
 *   <li>删除 DELETE /api/org/delete/{id}</li>
 * </ul>
 *
 * <p>权限：/api/org/** 已加入 JWT 拦截器（未登录 401）。
 * 列表查询对所有已登录角色开放（机构管理员仅返回本机构）；
 * 新增/编辑/删除仅监管员（REGULATOR）可操作，否则 403。</p>
 */
@RestController
@RequestMapping("/api/org")
@RequiredArgsConstructor
public class OrgController {

    private final InstitutionService institutionService;

    /** 分页查询机构列表 */
    @GetMapping("/list")
    public Result<PageResult<SysInstitution>> list(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) String orgName) {
        LoginUser loginUser = UserContext.get();
        PageResult<SysInstitution> result;
        if (loginUser != null && "INSTITUTION_ADMIN".equals(loginUser.getRole())) {
            // 机构管理员仅查询本机构
            result = institutionService.pageByInstitution(pageNum, pageSize, orgName, loginUser.getInstitutionId());
        } else {
            // 监管员查询全部机构
            result = institutionService.page(pageNum, pageSize, orgName);
        }
        return Result.success(result);
    }

    /** 新增机构（仅监管员） */
    @PostMapping("/add")
    public Result<Void> add(@Valid @RequestBody InstitutionDTO dto) {
        checkRegulator();
        institutionService.add(dto);
        return Result.success();
    }

    /** 编辑机构（仅监管员） */
    @PutMapping("/update")
    public Result<Void> update(@Valid @RequestBody InstitutionDTO dto) {
        checkRegulator();
        institutionService.update(dto);
        return Result.success();
    }

    /** 删除机构（仅监管员） */
    @DeleteMapping("/delete/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        checkRegulator();
        institutionService.delete(id);
        return Result.success();
    }

    /** 写操作权限校验：仅监管员可新增/编辑/删除，否则 403 */
    private void checkRegulator() {
        LoginUser loginUser = UserContext.get();
        if (loginUser == null || !"REGULATOR".equals(loginUser.getRole())) {
            throw new BusinessException(403, "无权限操作，仅监管员可新增/编辑/删除机构");
        }
    }
}
