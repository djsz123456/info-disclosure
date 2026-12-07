package org.wlw.info.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 披露数据导入批次主表（disclosure_import_batch）
 *
 * <p>一次「确认导入」产生一个批次：关联模板定义 + 机构，记录成功/失败行数与状态。</p>
 * <p>status：1 全部成功 / 2 部分成功 / 3 全部失败（预留）。</p>
 */
@Data
@TableName("disclosure_import_batch")
public class DisclosureImportBatch {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 批次号（IMP + 时间戳 + 随机数，后端生成，唯一） */
    private String batchNo;

    /** 模板ID（关联 sys_template.id，联动模板定义模块） */
    private Long templateId;

    /** 机构ID（单机构批次=目标机构；监管员跨机构批量导入时为 null） */
    private Long institutionId;

    /** 成功行数 */
    private Integer successCount;

    /** 失败行数 */
    private Integer failCount;

    /** 状态 1全部成功 2部分成功 3全部失败 */
    private Integer status;

    /** 操作人账号 */
    private String operator;

    /** 创建时间 */
    private LocalDateTime createTime;
}
