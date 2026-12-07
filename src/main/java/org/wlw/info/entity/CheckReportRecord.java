package org.wlw.info.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 合规报告生成记录（check_report_record，可选）
 *
 * <p>记录每次「导出报告」操作，便于溯源；课设仅记录文件名，不落真实文件。</p>
 */
@Data
@TableName("check_report_record")
public class CheckReportRecord {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 检查批次ID（关联 check_batch.id） */
    private Long batchId;

    /** 机构ID（关联 sys_institution.id，汇总报告为空） */
    private Long orgId;

    /** 报告类型 SUMMARY汇总 / DETAIL单机构 */
    private String reportType;

    /** 文件路径（课设仅记录文件名） */
    private String filePath;

    /** 生成人账号 */
    private String createBy;

    /** 生成时间 */
    private LocalDateTime createTime;
}
