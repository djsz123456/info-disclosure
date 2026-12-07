package org.wlw.info.dto;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 问题项明细出参
 */
@Data
public class CheckIssueVO {

    private Long id;

    private Long resultId;

    private Long ruleId;

    private String ruleName;

    private String fieldName;

    private String ruleDesc;

    private String actualValue;

    private String expectedValue;

    private Integer deductScore;

    private String suggestion;

    private LocalDateTime createTime;
}
