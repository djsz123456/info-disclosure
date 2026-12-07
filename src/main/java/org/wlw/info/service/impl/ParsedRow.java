package org.wlw.info.service.impl;

import lombok.Data;

import java.util.Map;

/**
 * 解析后的单行数据（内部模型，仅用于预览缓存与导入事务）
 */
@Data
class ParsedRow {

    /** Excel 数据行号（从 1 开始，不含表头） */
    private int rowNum;

    /** 机构ID */
    private Long institutionId;

    /** 机构名称（解析时已查询） */
    private String institutionName;

    /** 该行字段数据（key=字段名 value=字段值） */
    private Map<String, Object> fieldData;

    /** 是否校验通过 */
    private boolean valid;

    /** 错误原因（多条错误以「；」分隔） */
    private String errorMsg;
}
