package org.wlw.info.dto;

import lombok.Data;

/**
 * 引擎首页指标卡片出参
 */
@Data
public class CheckOverviewVO {

    /** 总检查批次 */
    private Long totalBatches;

    /** 最新批次ID（无批次时为空） */
    private Long latestBatchId;

    private String latestBatchNo;

    /** 本批次机构数 */
    private Integer institutionCount;

    private Integer passCount;

    private Integer warnCount;

    private Integer failCount;

    /** 合格率（百分比 0-100，无机构时为 0） */
    private Integer passRate;
}
