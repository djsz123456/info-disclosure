package org.wlw.info.dto;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 执行日志出参
 */
@Data
public class CheckLogVO {

    private Long id;

    private Long batchId;

    private String batchNo;

    private String level;

    private String message;

    private Long costTime;

    private LocalDateTime createTime;
}
