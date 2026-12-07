package org.wlw.info.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 合规检查批次（check_batch）
 *
 * <p>一次「发起检查」产生一个批次：关联模板定义 + 披露数据批次（可选溯源），
 * 记录触发方式、检查范围、机构总数与合格/预警/不合格统计、执行状态与耗时。</p>
 */
@Data
@TableName("check_batch")
public class CheckBatch {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 批次号（ENG + 时间戳 + 随机数，唯一） */
    private String batchNo;

    /** 模板ID（关联 sys_template.id） */
    private Long templateId;

    /** 披露数据批次ID（关联 disclosure_import_batch.id，空=最新） */
    private Long dataBatchId;

    /** 触发方式 1手动 2定时(预留) */
    private Integer triggerType;

    /** 检查范围 1全量 2本机构 */
    private Integer scope;

    /** 机构ID（范围=本机构时，关联 sys_institution.id） */
    private Long orgId;

    /** 机构总数 */
    private Integer totalCount;

    /** 合格机构数 */
    private Integer passCount;

    /** 预警机构数 */
    private Integer warnCount;

    /** 不合格机构数 */
    private Integer failCount;

    /** 状态 0进行中 1完成 2失败 */
    private Integer status;

    /** 耗时（毫秒） */
    private Long costTime;

    /** 发起人账号 */
    private String createBy;

    /** 创建时间 */
    private LocalDateTime createTime;

    /** 完成时间 */
    private LocalDateTime finishTime;
}
