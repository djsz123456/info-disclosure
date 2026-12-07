package org.wlw.info.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDate;
import java.util.List;

/**
 * 模板新增/编辑入参（含动态字段，级联保存）
 */
@Data
public class SuperviseTemplateDTO {

    /** 模板ID（编辑时必传，新增时不传） */
    private Long id;

    /** 模板名称 */
    @NotBlank(message = "模板名称不能为空")
    private String name;

    /** 产出范围 */
    @NotBlank(message = "产出范围不能为空")
    private String outputScope;

    /** 截止时间（日期） */
    @NotNull(message = "截止时间不能为空")
    private LocalDate deadline;

    /** 状态 1启用 0停用 */
    private Integer status;

    /** 动态字段配置（至少一项） */
    @NotEmpty(message = "至少配置一个字段")
    @Valid
    private List<SuperviseTemplateFieldDTO> fields;
}
