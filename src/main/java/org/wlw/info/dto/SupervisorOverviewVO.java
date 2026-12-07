package org.wlw.info.dto;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 监管视图 - 辖区合规全景概览（指标卡 + 饼图 + 趋势）
 */
@Data
public class SupervisorOverviewVO {

    /** 机构总数（启用机构，排除监管总局） */
    private Integer totalOrgCount;

    /** 已披露机构数 */
    private Integer disclosedCount;

    /** 披露率（%） */
    private Integer discloseRate;

    private Integer passCount;

    private Integer warnCount;

    private Integer failCount;

    private Integer passRate;

    private Integer warnRate;

    private Integer failRate;

    /** 平均合规分 */
    private Double avgScore;

    private Long latestBatchId;

    private String latestBatchNo;

    /** 最新批次时间 */
    private LocalDateTime latestBatchTime;

    /** 合规状态分布（饼图）：合格/预警/不合格 */
    private List<NameValueVO> statusDistribution;

    /** 趋势（近批次平均分） */
    private List<TrendPointVO> trend;
}
