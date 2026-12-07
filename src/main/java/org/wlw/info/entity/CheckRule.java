package org.wlw.info.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 合规检查结果表（check_rule）
 *
 * <p>一次「执行检查」的结果记录：关联模板定义 + 机构，保存必填率/格式率/得分/备注等。</p>
 */
@Data
@TableName("check_rule")
public class CheckRule {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 关联模板ID（sys_template.id） */
    private Long templateId;

    /** 被检查机构ID（sys_institution.id） */
    private Long institutionId;

    /** 必填完成率（0-100） */
    private Integer requiredRate;

    /** 格式合规率（0-100） */
    private Integer formatRate;

    /** 检查得分（0-100，必填 50% + 格式 50%） */
    private Integer score;

    /** 状态 1通过 0不通过 2待检（预留） */
    private Integer status;

    /** 备注（如：缺失字段 X、格式错误 Y） */
    private String remark;

    /** 操作人（执行检查的账号） */
    private String operator;

    /** 检查时间 */
    private LocalDateTime checkTime;

    /** 创建时间 */
    private LocalDateTime createTime;

    /** 更新时间 */
    private LocalDateTime updateTime;
}
