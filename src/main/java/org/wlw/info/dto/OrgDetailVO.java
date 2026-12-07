package org.wlw.info.dto;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 机构注册全量信息 + 最后披露时间
 */
@Data
public class OrgDetailVO {

    private Long id;

    private String orgName;

    /** 统一社会信用代码 */
    private String creditCode;

    private String contactPerson;

    private String phone;

    private String address;

    /** 状态 1启用 0禁用 */
    private Integer status;

    private LocalDateTime createTime;

    /** 最后披露时间（联查披露数据表） */
    private LocalDateTime lastDiscloseTime;
}
