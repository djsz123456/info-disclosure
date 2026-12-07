package org.wlw.info.dto;

import lombok.Data;

/**
 * 趋势点（近批次平均分）
 */
@Data
public class TrendPointVO {

    /** 日期（yyyy-MM-dd） */
    private String date;

    /** 平均分 */
    private Double avgScore;
}
