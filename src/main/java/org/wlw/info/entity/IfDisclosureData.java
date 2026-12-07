package org.wlw.info.entity;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("if_disclosure_data")
public class IfDisclosureData {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long orgId;
    private String reportPeriod;
    private String paidCapital;
    private BigDecimal expectedYield;
    private LocalDate discloseDate;
    private String rawContent;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    private Integer delFlag;
}