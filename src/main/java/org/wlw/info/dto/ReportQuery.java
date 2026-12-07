package org.wlw.info.dto;

import lombok.Data;

/**
 * 合规结果输出 - 列表过滤条件（服务层参数载体，非请求绑定）
 */
@Data
public class ReportQuery {

    /** 批次ID */
    private Long batchId;

    /** 机构名称（监管员可模糊过滤） */
    private String orgName;

    /** 模板ID */
    private Long templateId;

    /** 合规状态 1合格 2预警 3不合格 */
    private Integer status;

    /** 检查时间范围-起（yyyy-MM-dd HH:mm:ss） */
    private String startTime;

    /** 检查时间范围-止（yyyy-MM-dd HH:mm:ss） */
    private String endTime;
}
