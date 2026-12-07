package org.wlw.info.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;
import org.wlw.info.dto.TrendPointVO;
import org.wlw.info.entity.CheckResult;

import java.util.List;

@Mapper
public interface CheckResultMapper extends BaseMapper<CheckResult> {

    /**
     * 近批次平均分趋势（近30个批次，按批次时间升序）。
     * 供监管视图趋势图使用。
     */
    @Select("""
            SELECT DATE_FORMAT(b.create_time, '%Y-%m-%d') AS date,
                   ROUND(AVG(r.score), 1) AS avg_score
            FROM check_batch b
            LEFT JOIN check_result r ON r.batch_id = b.id
            GROUP BY b.id, DATE_FORMAT(b.create_time, '%Y-%m-%d')
            ORDER BY b.create_time ASC
            LIMIT 30
            """)
    List<TrendPointVO> selectTrend();
}
