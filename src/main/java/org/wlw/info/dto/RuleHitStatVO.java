package org.wlw.info.dto;

import lombok.Data;

import java.util.List;

/**
 * 规则命中统计出参（规则命中分析）
 */
@Data
public class RuleHitStatVO {

    private Long ruleId;

    private String ruleName;

    private String fieldName;

    /** 模板名称（取自批次对应模板） */
    private String templateName;

    /** 命中机构数 */
    private Integer hitCount;

    /** 批次机构总数 */
    private Integer totalCount;

    /** 命中率（百分比 0-100） */
    private Integer hitRate;

    /** 平均扣分 */
    private Double avgDeduct;

    /** 命中机构名列表（查看命中机构） */
    private List<String> hitOrgs;
}
