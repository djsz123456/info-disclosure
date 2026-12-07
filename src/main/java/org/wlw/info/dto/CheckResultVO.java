package org.wlw.info.dto;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 机构合规结果出参（批次明细列表项）
 */
@Data
public class CheckResultVO {

    private Long id;

    private Long batchId;

    private Long orgId;

    /** 机构名称（关联 sys_institution.org_name） */
    private String orgName;

    private Long templateId;

    private String templateName;

    /** 合规分（0-100） */
    private Integer score;

    /** 结果等级 1合格 2预警 3不合格 */
    private Integer status;

    /** 问题项数 */
    private Integer issueCount;

    private LocalDateTime createTime;
}
