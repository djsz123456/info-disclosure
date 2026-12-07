package org.wlw.info.dto;

import lombok.Data;

/**
 * 合规结果输出 - 指标卡片
 */
@Data
public class ReportMetricsVO {

    /** 总机构数 */
    private Integer totalCount;

    /** 合格率（%） */
    private Integer passRate;

    /** 预警率（%） */
    private Integer warnRate;

    /** 不合格率（%） */
    private Integer failRate;

    /** 平均分（1位小数） */
    private Double avgScore;
}
