package org.wlw.info.dto;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 督办单出参（列表/详情）
 */
@Data
public class OrgSuperviseVO {

    private Long id;

    private Long orgId;

    private String orgName;

    private Long supervisorId;

    private String supervisorName;

    private String requirement;

    private LocalDateTime deadline;

    private String remark;

    /** 0待接收 1已接收 2已完成 */
    private Integer status;

    /** 已接收后是否存在新的披露导入（用于前端「完成」按钮禁用态） */
    private Boolean hasNewDisclose;

    private LocalDateTime createTime;

    private LocalDateTime receiveTime;

    private String receiveBy;

    private LocalDateTime finishTime;

    private String finishBy;
}
