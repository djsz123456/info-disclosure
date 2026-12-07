package org.wlw.info.dto;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 导入批次历史出参
 */
@Data
public class ImportBatchVO {

    private Long id;

    private String batchNo;

    private Long templateId;

    private String templateName;

    private Long institutionId;

    /** 机构名称（监管员跨机构批次时为「跨机构批次」） */
    private String institutionName;

    private Integer successCount;

    private Integer failCount;

    private Integer status;

    private String operator;

    private LocalDateTime createTime;
}
