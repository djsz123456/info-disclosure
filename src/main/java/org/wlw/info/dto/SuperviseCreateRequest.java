package org.wlw.info.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 发起督办入参
 */
@Data
public class SuperviseCreateRequest {

    /** 机构ID */
    @NotNull(message = "请选择机构")
    private Long orgId;

    /** 督办要求 */
    @NotBlank(message = "督办要求不能为空")
    private String requirement;

    /** 截止时间（yyyy-MM-dd HH:mm:ss） */
    @NotBlank(message = "请选择截止时间")
    private String deadline;

    /** 备注 */
    private String remark;
}
