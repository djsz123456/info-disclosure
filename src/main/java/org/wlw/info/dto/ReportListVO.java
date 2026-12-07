package org.wlw.info.dto;

import lombok.Data;

/**
 * 合规结果输出 - 列表响应（指标 + 分页）
 */
@Data
public class ReportListVO {

    private ReportMetricsVO metrics;

    private PageResult<ReportResultVO> page;
}
