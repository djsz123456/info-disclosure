package org.wlw.info.entity;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("if_compliance_rule")
public class IfComplianceRule {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String ruleCode;
    private String checkDimension;
    private String fieldName;
    private Integer deductScore;
    private String ruleDesc;
    private Integer enable;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}