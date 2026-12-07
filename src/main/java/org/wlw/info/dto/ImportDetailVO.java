package org.wlw.info.dto;

import lombok.Data;

import java.util.Map;

/**
 * 导入明细出参
 */
@Data
public class ImportDetailVO {

    private Long id;

    private Integer rowNum;

    private Long institutionId;

    private String institutionName;

    private Map<String, Object> fieldData;

    /** 状态 1成功 2失败 */
    private Integer status;

    private String errorMsg;
}
