package org.wlw.info.entity;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("if_compliance_task")
public class IfComplianceTask {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long orgId;
    private String taskName;
    private Integer taskStatus;
    private Integer totalScore;
    private LocalDateTime checkTime;
    private String createBy;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    private Integer delFlag;
}