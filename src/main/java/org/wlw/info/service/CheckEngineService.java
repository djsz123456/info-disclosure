package org.wlw.info.service;

import org.wlw.info.dto.CheckBatchDetailVO;
import org.wlw.info.dto.CheckBatchVO;
import org.wlw.info.dto.CheckIssueVO;
import org.wlw.info.dto.CheckLogVO;
import org.wlw.info.dto.CheckOverviewVO;
import org.wlw.info.dto.CheckStartRequest;
import org.wlw.info.dto.CheckStartVO;
import org.wlw.info.dto.PageResult;
import org.wlw.info.dto.RuleHitStatVO;

import java.util.List;

/**
 * 合规检查引擎核心服务
 *
 * <p>执行流程：定规则 → 报数据 → 查问题 → 算分 → 出结果。</p>
 */
public interface CheckEngineService {

    /** 发起检查（监管员），返回批次号与统计概览 */
    CheckStartVO start(CheckStartRequest request);

    /** 批次分页（监管员全量，机构管理员仅本机构） */
    PageResult<CheckBatchVO> batchList(Integer pageNum, Integer pageSize,
                                       String batchNo, String templateName, Integer status);

    /** 批次详情：批次概览 + 机构结果分页（机构管理员限本机构） */
    CheckBatchDetailVO batchDetail(Long batchId, Integer pageNum, Integer pageSize);

    /** 问题项列表（resultId；机构管理员限本机构） */
    List<CheckIssueVO> resultIssues(Long resultId);

    /** 规则命中统计（监管员，TopN） */
    List<RuleHitStatVO> ruleHitStats(Long batchId, Integer topN);

    /** 执行日志分页（监管员） */
    PageResult<CheckLogVO> logList(Long batchId, Integer pageNum, Integer pageSize);

    /** 首页指标卡片 */
    CheckOverviewVO overview();
}
