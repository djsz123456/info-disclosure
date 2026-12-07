package org.wlw.info.dto;

import lombok.Data;

import java.util.List;

/**
 * 批次明细出参（批次基础信息 + 行明细）
 */
@Data
public class ImportBatchDetailVO {

    private Long batchId;

    private String batchNo;

    private String templateName;

    private String institutionName;

    private Integer successCount;

    private Integer failCount;

    private Integer status;

    private List<ImportDetailVO> details;
}
