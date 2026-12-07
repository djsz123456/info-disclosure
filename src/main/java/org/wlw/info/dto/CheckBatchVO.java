package org.wlw.info.dto;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 检查批次列表出参
 */
@Data
public class CheckBatchVO {

    private Long id;

    private String batchNo;

    private Long templateId;

    /** 模板名称（关联 sys_template.name） */
    private String templateName;

    private Long dataBatchId;

    /** 溯源披露数据批次号 */
    private String dataBatchNo;

    /** 触发方式 1手动 2定时 */
    private Integer triggerType;

    /** 检查范围 1全量 2本机构 */
    private Integer scope;

    private Long orgId;

    /** 机构名称（范围=本机构时） */
    private String orgName;

    private Integer totalCount;

    private Integer passCount;

    private Integer warnCount;

    private Integer failCount;

    /** 状态 0进行中 1完成 2失败 */
    private Integer status;

    private Long costTime;

    private String createBy;

    private LocalDateTime createTime;

    private LocalDateTime finishTime;
}
