package org.wlw.info.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 机构入驻申请表（org_apply）
 *
 * <p>游客提交入驻申请（不含信用代码），监管员审核通过时：
 * 后台自动生成统一社会信用代码 → 创建机构 + 机构管理员账号。</p>
 * <p>status：0 待审核 / 1 通过 / 2 拒绝。</p>
 */
@Data
@TableName("org_apply")
public class OrgApply {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 机构名称 */
    private String orgName;

    /** 法人姓名 */
    private String legalPerson;

    /** 法人身份证号（18位） */
    private String idCard;

    /** 联系邮箱（用于接收验证码） */
    private String email;

    /** 初始密码（BCrypt 加密存储；为空则审核通过后默认 123456） */
    private String password;

    /** 状态 0待审核 1通过 2拒绝 */
    private Integer status;

    /** 拒绝原因 */
    private String reason;

    /** 审核通过后生成的机构ID（关联 sys_institution.id） */
    private Long orgId;

    /** 审核通过后生成的用户ID（关联 sys_user.id） */
    private Long userId;

    /** 申请时间 */
    private LocalDateTime createTime;
}
