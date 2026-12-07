package org.wlw.info.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 发起合规检查入参
 */
@Data
public class CheckStartRequest {

    /** 模板ID（关联 sys_template.id） */
    @NotNull(message = "请选择模板")
    private Long templateId;

    /** 披露数据批次ID（关联 disclosure_import_batch.id，可选，空=最新） */
    private Long dataBatchId;

    /** 检查范围 ALL 全量 / ORG 本机构 */
    @NotBlank(message = "请选择检查范围")
    private String scope;

    /** 机构ID（范围=本机构时指定，监管员可选；机构管理员默认取本人机构） */
    private Long orgId;
}
