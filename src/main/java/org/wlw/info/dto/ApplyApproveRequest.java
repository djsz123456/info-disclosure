package org.wlw.info.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 审核通过入参
 */
@Data
public class ApplyApproveRequest {

    @NotNull(message = "申请ID不能为空")
    private Long applyId;
}
