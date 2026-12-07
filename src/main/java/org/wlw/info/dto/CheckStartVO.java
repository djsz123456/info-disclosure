package org.wlw.info.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 发起检查出参：返回批次号与统计概览
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class CheckStartVO {

    private Long batchId;

    private String batchNo;

    /** 机构总数 */
    private Integer totalCount;

    /** 合格机构数 */
    private Integer passCount;

    /** 预警机构数 */
    private Integer warnCount;

    /** 不合格机构数 */
    private Integer failCount;

    /** 耗时（毫秒） */
    private Long costTime;
}
