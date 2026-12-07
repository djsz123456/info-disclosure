package org.wlw.info.dto;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 合规结果输出 - 报告预览数据
 */
@Data
public class ReportPreviewVO {

    private String batchNo;

    /** 机构名称 */
    private String orgName;

    /** 统一社会信用代码 */
    private String creditCode;

    private String templateName;

    /** 检查时间（批次完成时间） */
    private LocalDateTime checkTime;

    /** 合规分 */
    private Integer score;

    /** 合规状态 1合格 2预警 3不合格 */
    private Integer status;

    /** 问题数 */
    private Integer issueCount;

    /** 批次机构总数 */
    private Integer totalCount;

    /** 问题清单 + 整改建议 */
    private List<CheckIssueVO> issues;
}
