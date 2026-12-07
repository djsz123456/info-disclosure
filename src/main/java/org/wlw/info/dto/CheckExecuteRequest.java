package org.wlw.info.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 执行合规检查入参
 */
@Data
public class CheckExecuteRequest {

    /** 模板ID */
    @NotNull(message = "请选择模板")
    private Long templateId;

    /** 机构ID */
    @NotNull(message = "请选择机构")
    private Long institutionId;
}
