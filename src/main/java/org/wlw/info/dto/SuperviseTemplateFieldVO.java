package org.wlw.info.dto;

import lombok.Data;

/**
 * 模板动态字段配置出参
 */
@Data
public class SuperviseTemplateFieldVO {

    private Long id;

    private String fieldName;

    /** 是否必填 1必填 0选填 */
    private Integer required;

    private String fieldType;

    private String formatRule;

    private Integer sort;
}
