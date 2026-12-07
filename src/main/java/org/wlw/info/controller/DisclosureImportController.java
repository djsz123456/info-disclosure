package org.wlw.info.controller;

import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.wlw.info.common.BusinessException;
import org.wlw.info.common.LoginUser;
import org.wlw.info.common.Result;
import org.wlw.info.common.UserContext;
import org.wlw.info.dto.ImportBatchDetailVO;
import org.wlw.info.dto.ImportBatchVO;
import org.wlw.info.dto.ImportConfirmRequest;
import org.wlw.info.dto.ImportConfirmResultVO;
import org.wlw.info.dto.ImportParseResultVO;
import org.wlw.info.dto.PageResult;
import org.wlw.info.service.DisclosureImportService;
import org.wlw.info.service.OperationLogService;

/**
 * 信息披露批量导入接口（/api/disclosure/import）
 *
 * <p>鉴权说明（与 WebConfig 拦截器配合）：
 * <ul>
 *   <li>所有接口强制登录（JwtAuthInterceptor 拦截 /api/disclosure/**，游客 401）</li>
 *   <li>读接口（模板下载/解析/历史/明细）：登录即可</li>
 *   <li>写接口（确认导入/错误报告）：需 INSTITUTION_ADMIN 或 REGULATOR（监管员视为高权限）</li>
 *   <li>机构管理员仅可导入/查看「本机构」数据；监管员纵观全局（在 Service 层按角色限定）</li>
 * </ul>
 */
@RestController
@RequestMapping("/api/disclosure/import")
@RequiredArgsConstructor
public class DisclosureImportController {

    private final DisclosureImportService disclosureImportService;
    private final OperationLogService operationLogService;

    /** 下载 Excel 模板（登录） */
    @GetMapping("/template/download")
    public void downloadTemplate(@RequestParam Long templateId, HttpServletResponse response) {
        requireLogin();
        disclosureImportService.downloadTemplate(templateId, response);
        operationLogService.saveLog(currentUsername(), "EXPORT", "下载导入模板(ID:" + templateId + ")");
    }

    /** 上传解析预览（登录） */
    @PostMapping("/parse")
    public Result<ImportParseResultVO> parse(@RequestParam Long templateId,
                                             @RequestParam("file") MultipartFile file) {
        requireLogin();
        return Result.success(disclosureImportService.parse(templateId, file));
    }

    /** 确认导入成功数据（INSTITUTION_ADMIN / REGULATOR） */
    @PostMapping("/confirm")
    public Result<ImportConfirmResultVO> confirm(@RequestBody @Valid ImportConfirmRequest request) {
        checkAdmin();
        ImportConfirmResultVO vo = disclosureImportService.confirm(request);
        operationLogService.saveLog(currentUsername(), "IMPORT_CONFIRM", "确认导入批次:" + vo.getBatchNo());
        return Result.success(vo);
    }

    /** 导入批次历史（登录） */
    @GetMapping("/history")
    public Result<PageResult<ImportBatchVO>> history(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) Long templateId,
            @RequestParam(required = false) Long institutionId,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) String startTime,
            @RequestParam(required = false) String endTime) {
        requireLogin();
        return Result.success(disclosureImportService.history(
                pageNum, pageSize, templateId, institutionId, status, startTime, endTime));
    }

    /** 批次明细（登录） */
    @GetMapping("/history/{id}/details")
    public Result<ImportBatchDetailVO> details(@PathVariable Long id) {
        requireLogin();
        return Result.success(disclosureImportService.details(id));
    }

    /** 导出批次错误报告（INSTITUTION_ADMIN / REGULATOR） */
    @GetMapping("/history/{id}/error-report")
    public void exportErrorReport(@PathVariable Long id, HttpServletResponse response) {
        checkAdmin();
        disclosureImportService.exportErrorReport(id, response);
    }

    /** 导出预览（未确认导入）错误报告（INSTITUTION_ADMIN / REGULATOR） */
    @GetMapping("/error-report/preview")
    public void exportPreviewErrorReport(@RequestParam String previewToken, HttpServletResponse response) {
        checkAdmin();
        disclosureImportService.exportPreviewErrorReport(previewToken, response);
    }

    /** 读操作登录校验：未登录 401 */
    private void requireLogin() {
        if (UserContext.get() == null) {
            throw new BusinessException(401, "未登录或登录已过期");
        }
    }

    /**
     * 写操作权限校验：未登录 401；非机构管理员且非监管员 403。
     * 监管员(REGULATOR)按既有约定视为高权限，同样可写；机构范围内约束在 Service 层处理。
     */
    private void checkAdmin() {
        LoginUser loginUser = UserContext.get();
        if (loginUser == null) {
            throw new BusinessException(401, "未登录或登录已过期");
        }
        String role = loginUser.getRole();
        if (!"INSTITUTION_ADMIN".equals(role) && !"REGULATOR".equals(role)) {
            throw new BusinessException(403, "无权限操作，仅机构管理员或监管员可操作");
        }
    }

    private String currentUsername() {
        LoginUser loginUser = UserContext.get();
        return loginUser != null ? loginUser.getUsername() : "unknown";
    }
}
