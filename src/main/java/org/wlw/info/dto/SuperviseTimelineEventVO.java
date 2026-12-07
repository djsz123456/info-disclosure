package org.wlw.info.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 督办处理轨迹事件（发起 → 接收 → 完成）
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class SuperviseTimelineEventVO {

    private LocalDateTime time;

    /** 事件类型：发起督办 / 已接收 / 已完成 */
    private String type;

    /** 操作人账号 */
    private String operator;

    /** 备注 */
    private String remark;
}
