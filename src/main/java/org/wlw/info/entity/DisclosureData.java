package org.wlw.info.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Map;

/**
 * 真实披露数据主表（disclosure_data）
 *
 * <p>导入成功的数据行最终落库到本表，作为合规检查引擎的输入源。</p>
 * <p>field_data 以 JSON 保存动态字段（与模板定义的字段一一对应）。</p>
 */
@Data
@TableName(value = "disclosure_data", autoResultMap = true)
public class DisclosureData {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 模板ID（关联 sys_template.id） */
    private Long templateId;

    /** 机构ID（关联 sys_institution.id） */
    private Long institutionId;

    /** 字段数据（JSON，key=字段名 value=字段值） */
    @TableField(typeHandler = JacksonTypeHandler.class)
    private Map<String, Object> fieldData;

    /** 披露日期（优先取 field_data 中 disclose_date，缺失则取导入当天） */
    private LocalDate discloseDate;

    /** 创建时间 */
    private LocalDateTime createTime;
}
