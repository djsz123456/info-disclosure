package org.wlw.info.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 机构合规检查结果（check_result）
 *
 * <p>批次内每个被检查机构一条记录，唯一约束 batch_id + org_id。
 * 记录合规分、结果等级（1合格/2预警/3不合格）、问题项数与披露数据快照。</p>
 */
@Data
@TableName("check_result")
public class CheckResult {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 检查批次ID（关联 check_batch.id） */
    private Long batchId;

    /** 机构ID（关联 sys_institution.id） */
    private Long orgId;

    /** 模板ID（关联 sys_template.id） */
    private Long templateId;

    /** 合规分（0-100） */
    private Integer score;

    /** 结果等级 1合格 2预警 3不合格 */
    private Integer status;

    /** 问题项数 */
    private Integer issueCount;

    /** 披露数据快照（JSON，可选） */
    private String dataSnapshot;

    /** 创建时间 */
    private LocalDateTime createTime;
}
