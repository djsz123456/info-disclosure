package org.wlw.info.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 模板动态字段配置入参（新增/编辑时的一行字段）
 */
@Data
public class SuperviseTemplateFieldDTO {

    /** 字段名 */
    @NotBlank(message = "字段名不能为空")
    private String fieldName;

    /** 是否必填 1必填 0选填 */
    private Integer required;

    /** 字段类型 */
    @NotBlank(message = "字段类型不能为空")
    private String fieldType;

    /** 格式规则（正则/格式约束，可为空） */
    private String formatRule;

    /** 排序号 */
    private Integer sort;
}
