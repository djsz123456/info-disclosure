package org.wlw.info.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 生成新版本入参
 */
@Data
public class VersionGenerateRequest {

    /** 模板ID */
    @NotNull(message = "请选择模板")
    private Long templateId;

    /** 变更摘要（可为空，空则自动生成） */
    private String changeSummary;
}
