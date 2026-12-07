package org.wlw.info.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 审核拒绝入参
 */
@Data
public class ApplyRejectRequest {

    @NotNull(message = "申请ID不能为空")
    private Long applyId;

    @NotBlank(message = "拒绝原因不能为空")
    private String reason;
}
