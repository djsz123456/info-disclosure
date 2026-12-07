package org.wlw.info.service;

import org.wlw.info.dto.NotDisclosedVO;
import org.wlw.info.dto.OrgRankVO;
import org.wlw.info.dto.PageResult;
import org.wlw.info.dto.RuleHitStatVO;
import org.wlw.info.dto.SupervisorOverviewVO;

import java.util.List;

/**
 * 监管视图服务：辖区合规全景（指标 + 图表 + 排行），数据完全聚合自上游（机构/披露/引擎）。
 */
public interface SupervisorViewService {

    /** 全景概览（指标卡 + 饼图分布 + 趋势） */
    SupervisorOverviewVO overview(Long batchId, String startTime, String endTime);

    /** 机构合规排行分页（按分数降序） */
    PageResult<OrgRankVO> orgRank(Long batchId, Long templateId, Integer pageNum, Integer pageSize);

    /** 规则命中排行（TopN） */
    List<RuleHitStatVO> ruleHitRank(Long batchId, Integer topN);

    /** 未披露/异常机构列表 */
    PageResult<NotDisclosedVO> notDisclosed(Long batchId, Integer pageNum, Integer pageSize);
}
