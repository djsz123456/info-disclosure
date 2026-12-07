package org.wlw.info.dto;

import lombok.Data;

@Data
public class UserVO {

    private Long id;

    private String username;

    private String role;

    private String roleLabel;

    private String institution;

    private Long institutionId;

    private Integer status;
}
