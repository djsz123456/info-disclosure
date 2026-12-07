package org.wlw.info.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 机构实体（对应表 sys_institution）
 * 系统管理模块统一使用本表：既是「机构管理」页维护的互联网金融机构，
 * 也是用户表 sys_user.institution_id 关联的所属机构。
 */
@Data
@TableName("sys_institution")
public class SysInstitution {

    /** 机构ID */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 机构名称 */
    private String orgName;

    /** 统一社会信用代码（18位：前4位字母 + 后14位数字，唯一） */
    private String creditCode;

    /** 联系人（6位数字编号） */
    private String contactPerson;

    /** 联系电话 */
    private String phone;

    /** 地址 */
    private String address;

    /** 状态：1启用 / 0禁用 */
    private Integer status;

    /** 创建时间（MyBatis-Plus 自动填充） */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    /** 更新时间（MyBatis-Plus 自动填充） */
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
