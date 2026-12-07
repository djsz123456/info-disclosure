package org.wlw.info.dto;

import lombok.Data;

/**
 * 批次详情出参：批次概览 + 机构结果分页
 */
@Data
public class CheckBatchDetailVO {

    private CheckBatchVO batch;

    private PageResult<CheckResultVO> results;
}
