package org.wlw.info.dto;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 入驻申请出参（监管员审核列表）
 *
 * <p>creditCode：待审核为 null（前端显示「待生成」），审核通过后为系统生成的信用代码。</p>
 */
@Data
public class OrgApplyVO {

    private Long id;

    private String orgName;

    private String legalPerson;

    private String idCard;

    private String email;

    /** 状态 0待审核 1通过 2拒绝 */
    private Integer status;

    private String reason;

    private Long orgId;

    private Long userId;

    /** 统一社会信用代码（审核通过后生成，待审为 null） */
    private String creditCode;

    private LocalDateTime createTime;
}
