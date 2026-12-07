package org.wlw.info.service;

import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.multipart.MultipartFile;
import org.wlw.info.dto.ImportBatchDetailVO;
import org.wlw.info.dto.ImportBatchVO;
import org.wlw.info.dto.ImportConfirmRequest;
import org.wlw.info.dto.ImportConfirmResultVO;
import org.wlw.info.dto.ImportParseResultVO;
import org.wlw.info.dto.PageResult;

/**
 * 信息披露批量导入服务
 *
 * <ul>
 *   <li>downloadTemplate —— 按模板定义动态生成 Excel 模板（含示例行 + 填写说明）</li>
 *   <li>parse —— 解析 Excel 并按模板动态字段校验，返回预览（成功/失败 + 错误原因）</li>
 *   <li>confirm —— 确认导入成功数据（事务：disclosure_data + 批次 + 明细）</li>
 *   <li>history / details —— 批次历史与明细（机构管理员仅见本机构）</li>
 *   <li>exportErrorReport / exportPreviewErrorReport —— 错误报告导出</li>
 * </ul>
 */
public interface DisclosureImportService {

    /** 下载 Excel 模板（按模板ID生成表头 + 示例行） */
    void downloadTemplate(Long templateId, HttpServletResponse response);

    /** 上传解析预览（按模板定义动态字段校验） */
    ImportParseResultVO parse(Long templateId, MultipartFile file);

    /** 确认导入成功数据（事务入库 + 写批次/明细） */
    ImportConfirmResultVO confirm(ImportConfirmRequest request);

    /** 分页查询导入批次历史 */
    PageResult<ImportBatchVO> history(int pageNum, int pageSize, Long templateId, Long institutionId,
                                      Integer status, String startTime, String endTime);

    /** 批次明细 */
    ImportBatchDetailVO details(Long id);

    /** 导出批次错误报告 Excel */
    void exportErrorReport(Long batchId, HttpServletResponse response);

    /** 导出预览（未确认导入）错误报告 Excel */
    void exportPreviewErrorReport(String previewToken, HttpServletResponse response);
}
