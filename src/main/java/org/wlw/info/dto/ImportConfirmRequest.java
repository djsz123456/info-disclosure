package org.wlw.info.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 确认导入入参：仅回传预览令牌，服务端据此把成功行事务落库。
 */
@Data
public class ImportConfirmRequest {

    @NotBlank(message = "预览令牌不能为空")
    private String previewToken;
}
