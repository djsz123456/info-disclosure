package org.wlw.info.dto;

import lombok.Data;

/**
 * 审核通过结果（返回生成的信用代码 + 机构管理员账号信息，便于前端提示）
 */
@Data
public class ApproveResultVO {

    private Long orgId;

    private String orgName;

    /** 系统生成的统一社会信用代码 */
    private String creditCode;

    private Long userId;

    /** 生成的机构管理员账号 */
    private String username;

    /** 初始密码（申请人填写或默认 123456） */
    private String password;
}
