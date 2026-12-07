package org.wlw.info.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 合规检查问题项明细（check_issue）
 *
 * <p>逐规则命中记录：关联结果 + 规则，保存规则名、字段、描述、实际/预期值、
 * 扣分与整改建议。规则由引擎按模板动态字段（sys_template_field）派生。</p>
 */
@Data
@TableName("check_issue")
public class CheckIssue {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 结果ID（关联 check_result.id） */
    private Long resultId;

    /** 规则ID（关联 sys_template_field.id） */
    private Long ruleId;

    /** 规则名（如 paid_capital必填校验） */
    private String ruleName;

    /** 字段名 */
    private String fieldName;

    /** 规则描述 */
    private String ruleDesc;

    /** 实际值 */
    private String actualValue;

    /** 预期值 */
    private String expectedValue;

    /** 扣分 */
    private Integer deductScore;

    /** 整改建议 */
    private String suggestion;

    /** 创建时间 */
    private LocalDateTime createTime;
}
