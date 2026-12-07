package org.wlw.info.dto;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 监管视图 - 未披露/异常机构项（督办用）
 */
@Data
public class NotDisclosedVO {

    private Long orgId;

    private String orgName;

    /** 统一社会信用代码 */
    private String creditCode;

    /** 状态：未披露 / 异常(不合格) / 预警 */
    private String status;

    /** 督办状态 0无督办 1督办中 2督办完成 */
    private Integer superviseStatus;

    /** 最后披露时间 */
    private LocalDateTime lastDiscloseTime;
}
