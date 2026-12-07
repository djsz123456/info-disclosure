package org.wlw.info.dto;

import lombok.Data;

/**
 * 监管视图 - 机构合规排行项
 */
@Data
public class OrgRankVO {

    /** 排名 */
    private Integer rank;

    private Long orgId;

    private String orgName;

    /** 区域（取机构地址） */
    private String region;

    /** 机构类型（课设静态占位） */
    private String orgType;

    private String batchNo;

    private Integer score;

    /** 合规状态 1合格 2预警 3不合格 */
    private Integer status;

    private Integer issueCount;

    /** 结果ID（跳转结果输出用） */
    private Long resultId;
}
