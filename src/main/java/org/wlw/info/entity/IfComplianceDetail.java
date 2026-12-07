package org.wlw.info.entity;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("if_compliance_detail")
public class IfComplianceDetail {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long taskId;
    private String checkDimension;
    private String fieldName;
    private String fieldDesc;
    private String originalValue;
    private Integer deductScore;
    private String suggestion;
    private LocalDateTime createTime;
    private Integer delFlag;
}