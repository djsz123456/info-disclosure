package org.wlw.info.dto;

import lombok.Data;

/**
 * 确认导入结果
 */
@Data
public class ImportConfirmResultVO {

    private Long batchId;

    private String batchNo;

    private Integer successCount;

    private Integer failCount;

    /** 状态 1全部成功 2部分成功 */
    private Integer status;
}
