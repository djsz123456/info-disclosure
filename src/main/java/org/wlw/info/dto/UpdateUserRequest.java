package org.wlw.info.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class UpdateUserRequest {

    @NotNull(message = "ID不能为空")
    private Long id;

    @NotBlank(message = "账号不能为空")
    private String username;

    @NotBlank(message = "角色不能为空")
    private String role;

    private Long institutionId;

    private Integer status;
}
