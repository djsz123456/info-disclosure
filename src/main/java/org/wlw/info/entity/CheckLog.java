package org.wlw.info.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 合规检查执行日志（check_log）
 *
 * <p>记录某批次执行过程中的关键信息与异常（可选模块，供「检查日志」页展示）。</p>
 */
@Data
@TableName("check_log")
public class CheckLog {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 检查批次ID（关联 check_batch.id） */
    private Long batchId;

    /** 级别 INFO/WARN/ERROR */
    private String level;

    /** 日志内容 */
    private String message;

    /** 耗时（毫秒） */
    private Long costTime;

    /** 记录时间 */
    private LocalDateTime createTime;
}
