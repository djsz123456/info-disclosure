package org.wlw.info.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * 披露数据导入明细表（disclosure_import_detail）
 *
 * <p>一个批次对应多行明细（成功行 + 失败行），失败行记录错误原因。</p>
 * <p>field_data 以 JSON 形式保存该行各动态字段的原始值（联动模板定义字段）。</p>
 */
@Data
@TableName(value = "disclosure_import_detail", autoResultMap = true)
public class DisclosureImportDetail {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 批次ID（关联 disclosure_import_batch.id） */
    private Long batchId;

    /** Excel 数据行号（从 1 开始，不含表头） */
    private Integer rowNum;

    /** 机构ID（关联 sys_institution.id） */
    private Long institutionId;

    /** 该行字段数据（JSON，key=字段名 value=字段值） */
    @TableField(typeHandler = JacksonTypeHandler.class)
    private Map<String, Object> fieldData;

    /** 状态 1成功 2失败 */
    private Integer status;

    /** 错误原因（失败行记录，成功行为 null） */
    private String errorMsg;

    /** 创建时间 */
    private LocalDateTime createTime;
}
