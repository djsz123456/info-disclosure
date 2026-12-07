package org.wlw.info.service;

import jakarta.servlet.http.HttpServletResponse;
import org.wlw.info.dto.ReportListVO;
import org.wlw.info.dto.ReportPreviewVO;
import org.wlw.info.dto.ReportQuery;

/**
 * 合规结果输出服务：查询 - 概览 - 列表 - 预览 - 导出（不重复执行检查，仅聚合引擎结果）
 */
public interface ReportService {

    /** 结果分页 + 指标（监管员全量，机构管理员仅本机构） */
    ReportListVO list(ReportQuery query, Integer pageNum, Integer pageSize);

    /** 报告预览数据（JSON） */
    ReportPreviewVO preview(Long resultId);

    /** 导出文件流（汇总 / 单机构，Excel） */
    void export(Long batchId, Long orgId, HttpServletResponse response);
}
