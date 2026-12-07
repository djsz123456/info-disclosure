package org.wlw.info.dto;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 合规结果输出 - 列表行（聚合 check_result + check_batch + sys_institution + sys_template）
 */
@Data
public class ReportResultVO {

    /** 结果ID（check_result.id） */
    private Long resultId;

    private Long batchId;

    private String batchNo;

    private Long orgId;

    /** 机构名称 */
    private String orgName;

    private Long templateId;

    private String templateName;

    /** 合规分 */
    private Integer score;

    /** 合规状态 1合格 2预警 3不合格 */
    private Integer status;

    /** 问题数 */
    private Integer issueCount;

    /** 检查时间（取批次完成时间） */
    private LocalDateTime checkTime;
}
