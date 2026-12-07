package org.wlw.info.controller;

import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.wlw.info.common.BusinessException;
import org.wlw.info.common.LoginUser;
import org.wlw.info.common.Result;
import org.wlw.info.common.UserContext;
import org.wlw.info.dto.ReportListVO;
import org.wlw.info.dto.ReportPreviewVO;
import org.wlw.info.dto.ReportQuery;
import org.wlw.info.service.OperationLogService;
import org.wlw.info.service.ReportService;

/**
 * 合规结果输出接口（/api/report）
 *
 * <p>鉴权（与 WebConfig 拦截器配合，/api/report/** 强制登录，游客 401）：
 * <ul>
 *   <li>GET /list、/preview —— 登录即可；机构管理员在 Service 层限本机构</li>
 *   <li>GET /export —— 监管员汇总导出；机构管理员仅本机构；游客 401</li>
 * </ul>
 */
@RestController
@RequestMapping("/api/report")
@RequiredArgsConstructor
public class ReportController {

    private final ReportService reportService;
    private final OperationLogService operationLogService;

    /** 结果分页 + 指标 */
    @GetMapping("/list")
    public Result<ReportListVO> list(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) Long batchId,
            @RequestParam(required = false) String orgName,
            @RequestParam(required = false) Long templateId,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) String startTime,
            @RequestParam(required = false) String endTime) {
        requireLogin();
        ReportQuery query = new ReportQuery();
        query.setBatchId(batchId);
        query.setOrgName(orgName);
        query.setTemplateId(templateId);
        query.setStatus(status);
        query.setStartTime(startTime);
        query.setEndTime(endTime);
        return Result.success(reportService.list(query, pageNum, pageSize));
    }

    /** 报告预览数据（JSON） */
    @GetMapping("/preview")
    public Result<ReportPreviewVO> preview(@RequestParam Long resultId) {
        requireLogin();
        return Result.success(reportService.preview(resultId));
    }

    /** 导出文件流（Excel；监管员汇总 / 机构管理员单机构） */
    @GetMapping("/export")
    public void export(@RequestParam(required = false) Long batchId,
                       @RequestParam(required = false) Long orgId,
                       HttpServletResponse response) {
        requireLogin();
        LoginUser user = UserContext.get();
        operationLogService.saveLog(user != null ? user.getUsername() : "unknown", "EXPORT",
                "导出合规报告(批次:" + batchId + ",机构:" + orgId + ")");
        reportService.export(batchId, orgId, response);
    }

    private void requireLogin() {
        if (UserContext.get() == null) {
            throw new BusinessException(401, "未登录或登录已过期");
        }
    }
}
