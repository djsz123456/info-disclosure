package org.wlw.info.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.wlw.info.dto.RuleHitStatVO;
import org.wlw.info.entity.CheckIssue;

import java.util.List;

@Mapper
public interface CheckIssueMapper extends BaseMapper<CheckIssue> {

    /**
     * 规则命中统计（TopN）：按规则分组统计命中机构数与平均扣分。
     * 命中机构数 = 该规则在批次内命中的去重机构数。
     */
    @Select("""
            SELECT i.rule_id   AS rule_id,
                   i.rule_name AS rule_name,
                   i.field_name AS field_name,
                   COUNT(DISTINCT r.org_id) AS hit_count,
                   ROUND(AVG(i.deduct_score), 2) AS avg_deduct
            FROM check_issue i
            JOIN check_result r ON i.result_id = r.id
            WHERE r.batch_id = #{batchId}
            GROUP BY i.rule_id, i.rule_name, i.field_name
            ORDER BY hit_count DESC, avg_deduct DESC
            LIMIT #{topN}
            """)
    List<RuleHitStatVO> selectHitStats(@Param("batchId") Long batchId, @Param("topN") Integer topN);

    /** 某规则在批次内命中的机构名列表（用于「查看命中机构」） */
    @Select("""
            SELECT DISTINCT o.org_name
            FROM check_issue i
            JOIN check_result r ON i.result_id = r.id
            JOIN sys_institution o ON r.org_id = o.id
            WHERE r.batch_id = #{batchId} AND i.rule_name = #{ruleName}
            ORDER BY o.org_name
            """)
    List<String> selectHitOrgNames(@Param("batchId") Long batchId, @Param("ruleName") String ruleName);
}
