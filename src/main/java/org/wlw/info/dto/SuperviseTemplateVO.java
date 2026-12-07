package org.wlw.info.dto;

import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 模板出参（列表/详情共用；详情接口才带 fields 明细）
 */
@Data
public class SuperviseTemplateVO {

    private Long id;

    private String code;

    private String name;

    private String outputScope;

    private LocalDate deadline;

    private Integer status;

    /** 必填字段数（列表页 Tag 展示） */
    private Integer requiredFieldCount;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;

    /** 字段明细（详情接口返回，列表接口为 null） */
    private List<SuperviseTemplateFieldVO> fields;
}
