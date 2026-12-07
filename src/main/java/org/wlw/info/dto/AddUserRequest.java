package org.wlw.info.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class AddUserRequest {

    @NotBlank(message = "账号不能为空")
    private String username;

    @NotBlank(message = "密码不能为空")
    private String password;

    @NotBlank(message = "角色不能为空")
    private String role;

    private Long institutionId;

    private Integer status;
}
