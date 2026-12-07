package org.wlw.info.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 监管督办单（org_supervise）
 *
 * <p>识别 → 发起 → 接收 → 整改 → 回流 全链路中的「督办单」实体。</p>
 */
@Data
@TableName("org_supervise")
public class OrgSupervise {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 被督办机构ID（关联 sys_institution.id） */
    private Long orgId;

    /** 机构名称（冗余） */
    private String orgName;

    /** 发起监管员用户ID */
    private Long supervisorId;

    /** 发起监管员账号 */
    private String supervisorName;

    /** 督办要求 */
    private String requirement;

    /** 截止时间 */
    private LocalDateTime deadline;

    /** 备注 */
    private String remark;

    /** 状态 0待接收 1已接收 2已完成 */
    private Integer status;

    /** 发起时间 */
    private LocalDateTime createTime;

    /** 接收时间 */
    private LocalDateTime receiveTime;

    /** 接收机构管理员账号 */
    private String receiveBy;

    /** 完成时间 */
    private LocalDateTime finishTime;

    /** 完成机构管理员账号 */
    private String finishBy;
}
