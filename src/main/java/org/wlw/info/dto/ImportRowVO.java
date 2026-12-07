package org.wlw.info.dto;

import lombok.Data;

import java.util.Map;

/**
 * 导入预览行（成功/失败通用）
 */
@Data
public class ImportRowVO {

    /** Excel 数据行号（从 1 开始，不含表头） */
    private Integer rowNum;

    /** 机构ID */
    private Long institutionId;

    /** 机构名称 */
    private String institutionName;

    /** 该行字段数据（key=字段名 value=字段值） */
    private Map<String, Object> fieldData;

    /** 状态 1成功 2失败 */
    private Integer status;

    /** 错误原因（失败行） */
    private String errorMsg;
}
