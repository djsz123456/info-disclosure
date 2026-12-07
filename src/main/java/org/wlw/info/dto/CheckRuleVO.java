package org.wlw.info.dto;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 合规检查结果出参
 */
@Data
public class CheckRuleVO {

    private Long id;

    private Long templateId;

    /** 模板名称（关联 sys_template.name） */
    private String templateName;

    private Long institutionId;

    private Integer requiredRate;

    private Integer formatRate;

    private Integer score;

    private Integer status;

    private String remark;

    private String operator;

    private LocalDateTime checkTime;
}
