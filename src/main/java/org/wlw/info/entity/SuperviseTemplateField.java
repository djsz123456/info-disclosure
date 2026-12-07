package org.wlw.info.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * 信息披露模板动态字段配置表（sys_template_field）
 */
@Data
@TableName("sys_template_field")
public class SuperviseTemplateField {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 所属模板ID */
    private Long templateId;

    /** 字段名 */
    private String fieldName;

    /** 是否必填 1必填 0选填 */
    private Integer required;

    /** 字段类型 TEXT/NUMBER/DATE/PERCENT/PHONE/EMAIL/URL/ENUM/REGEX 等 */
    private String fieldType;

    /** 格式规则（正则表达式或格式约束，可为空） */
    private String formatRule;

    /** 排序号 */
    private Integer sort;
}
