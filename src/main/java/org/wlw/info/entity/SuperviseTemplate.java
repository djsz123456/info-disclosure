package org.wlw.info.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 信息披露模板主表（sys_template）
 *
 * <p>模板只承载「基础信息 + 动态字段」，动态字段明细存于 sys_template_field。</p>
 */
@Data
@TableName("sys_template")
public class SuperviseTemplate {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 模板编码（唯一） */
    private String code;

    /** 模板名称 */
    private String name;

    /** 产出范围 */
    private String outputScope;

    /** 截止时间（日期） */
    private LocalDate deadline;

    /** 状态 1启用 0停用 */
    private Integer status;

    /** 创建时间 */
    private LocalDateTime createTime;

    /** 更新时间 */
    private LocalDateTime updateTime;
}
