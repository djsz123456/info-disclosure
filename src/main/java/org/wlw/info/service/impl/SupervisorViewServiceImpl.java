package org.wlw.info.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.wlw.info.common.BusinessException;
import org.wlw.info.dto.NameValueVO;
import org.wlw.info.dto.NotDisclosedVO;
import org.wlw.info.dto.OrgRankVO;
import org.wlw.info.dto.PageResult;
import org.wlw.info.dto.RuleHitStatVO;
import org.wlw.info.dto.SupervisorOverviewVO;
import org.wlw.info.entity.CheckBatch;
import org.wlw.info.entity.CheckResult;
import org.wlw.info.entity.DisclosureData;
import org.wlw.info.entity.OrgSupervise;
import org.wlw.info.entity.SuperviseTemplate;
import org.wlw.info.entity.SysInstitution;
import org.wlw.info.mapper.CheckBatchMapper;
import org.wlw.info.mapper.CheckIssueMapper;
import org.wlw.info.mapper.CheckResultMapper;
import org.wlw.info.mapper.DisclosureDataMapper;
import org.wlw.info.mapper.InstitutionMapper;
import org.wlw.info.mapper.OrgSuperviseMapper;
import org.wlw.info.mapper.SuperviseTemplateMapper;
import org.wlw.info.service.SupervisorViewService;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 监管视图实现。
 *
 * <p>全景闭环：指标 + 图表 + 排行，数据完全聚合自 sys_institution（机构）、
 * disclosure_data（披露）、check_batch/check_result/check_issue（引擎），只读无 CRUD。</p>
 * <p>评分逻辑：≥90 合格(1)、70~89 预警(2)、&lt;70 不合格(3)。</p>
 */
@Service
@RequiredArgsConstructor
public class SupervisorViewServiceImpl implements SupervisorViewService {

    private static final DateTimeFormatter DTF = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final CheckBatchMapper checkBatchMapper;
    private final CheckResultMapper checkResultMapper;
    private final CheckIssueMapper checkIssueMapper;
    private final InstitutionMapper institutionMapper;
    private final SuperviseTemplateMapper templateMapper;
    private final DisclosureDataMapper disclosureDataMapper;
    private final OrgSuperviseMapper orgSuperviseMapper;

    // ==================== 全景概览 ====================

    @Override
    public SupervisorOverviewVO overview(Long batchId, String startTime, String endTime) {
        // 机构总数（启用，排除监管总局 id=1）
        List<SysInstitution> orgs = enabledOrgs();
        int totalOrg = orgs.size();

        // 已披露机构：disclosure_data 中出现过的机构
        Set<Long> disclosedIds = disclosureDataMapper.selectList(new LambdaQueryWrapper<DisclosureData>()
                        .select(DisclosureData::getInstitutionId))
                .stream().map(DisclosureData::getInstitutionId)
                .filter(id -> id != null && id != 1L)
                .collect(Collectors.toSet());
        int disclosedCount = (int) orgs.stream().filter(o -> disclosedIds.contains(o.getId())).count();

        // 批次结果统计
        CheckBatch batch = resolveBatch(batchId, startTime, endTime);
        int pass = 0, warn = 0, fail = 0;
        long scoreSum = 0;
        int resultCount = 0;
        List<CheckResult> results = batch == null ? List.of()
                : checkResultMapper.selectList(new LambdaQueryWrapper<CheckResult>()
                        .eq(CheckResult::getBatchId, batch.getId()));
        for (CheckResult r : results) {
            int status = r.getStatus() == null ? 0 : r.getStatus();
            if (status == 1) {
                pass++;
            } else if (status == 2) {
                warn++;
            } else if (status == 3) {
                fail++;
            }
            scoreSum += r.getScore() == null ? 0 : r.getScore();
            resultCount++;
        }

        SupervisorOverviewVO vo = new SupervisorOverviewVO();
        vo.setTotalOrgCount(totalOrg);
        vo.setDisclosedCount(disclosedCount);
        vo.setDiscloseRate(totalOrg == 0 ? 0 : (int) Math.round(disclosedCount * 100.0 / totalOrg));
        vo.setPassCount(pass);
        vo.setWarnCount(warn);
        vo.setFailCount(fail);
        vo.setPassRate(pct(pass, resultCount));
        vo.setWarnRate(pct(warn, resultCount));
        vo.setFailRate(pct(fail, resultCount));
        vo.setAvgScore(resultCount == 0 ? 0D : Math.round(scoreSum * 10.0 / resultCount) / 10.0);
        if (batch != null) {
            vo.setLatestBatchId(batch.getId());
            vo.setLatestBatchNo(batch.getBatchNo());
            vo.setLatestBatchTime(batch.getFinishTime() != null ? batch.getFinishTime() : batch.getCreateTime());
        }
        vo.setStatusDistribution(List.of(
                new NameValueVO("合格", pass),
                new NameValueVO("预警", warn),
                new NameValueVO("不合格", fail)));
        vo.setTrend(checkResultMapper.selectTrend());
        return vo;
    }

    // ==================== 机构排行 ====================

    @Override
    public PageResult<OrgRankVO> orgRank(Long batchId, Long templateId, Integer pageNum, Integer pageSize) {
        CheckBatch batch = resolveBatch(batchId, null, null);

        LambdaQueryWrapper<CheckResult> wrapper = new LambdaQueryWrapper<CheckResult>()
                .eq(batch != null, CheckResult::getBatchId, batch == null ? null : batch.getId())
                .eq(templateId != null, CheckResult::getTemplateId, templateId)
                .orderByDesc(CheckResult::getScore)
                .orderByAsc(CheckResult::getId);
        Page<CheckResult> page = checkResultMapper.selectPage(new Page<>(pageNum, pageSize), wrapper);

        List<OrgRankVO> list = new ArrayList<>();
        Map<Long, SysInstitution> orgMap = orgMap(page.getRecords());
        Map<Long, String> batchMap = batchNoMap(page.getRecords());
        int startRank = (pageNum - 1) * pageSize + 1;
        for (int i = 0; i < page.getRecords().size(); i++) {
            CheckResult r = page.getRecords().get(i);
            SysInstitution org = orgMap.get(r.getOrgId());
            OrgRankVO vo = new OrgRankVO();
            vo.setRank(startRank + i);
            vo.setOrgId(r.getOrgId());
            vo.setOrgName(org == null ? null : org.getOrgName());
            vo.setRegion(org == null ? null : org.getAddress());
            vo.setOrgType("互联网金融机构");
            vo.setBatchNo(batchMap.get(r.getBatchId()));
            vo.setScore(r.getScore());
            vo.setStatus(r.getStatus());
            vo.setIssueCount(r.getIssueCount());
            vo.setResultId(r.getId());
            list.add(vo);
        }
        return new PageResult<>(list, page.getTotal());
    }

    // ==================== 规则命中排行 ====================

    @Override
    public List<RuleHitStatVO> ruleHitRank(Long batchId, Integer topN) {
        CheckBatch batch = resolveBatch(batchId, null, null);
        if (batch == null) {
            return List.of();
        }
        int total = batch.getTotalCount() == null ? 0 : batch.getTotalCount();
        List<RuleHitStatVO> stats = checkIssueMapper.selectHitStats(batch.getId(), topN);
        for (RuleHitStatVO s : stats) {
            s.setTemplateName(templateName(batch.getTemplateId()));
            s.setTotalCount(total);
            s.setHitRate(total <= 0 ? 0 : (int) Math.round(s.getHitCount() * 100.0 / total));
            s.setHitOrgs(checkIssueMapper.selectHitOrgNames(batch.getId(), s.getRuleName()));
        }
        return stats;
    }

    // ==================== 未披露/异常机构 ====================

    @Override
    public PageResult<NotDisclosedVO> notDisclosed(Long batchId, Integer pageNum, Integer pageSize) {
        List<SysInstitution> orgs = enabledOrgs();
        // 各机构最新披露时间
        Map<Long, LocalDateTime> lastDiscloseMap = new HashMap<>();
        disclosureDataMapper.selectList(new LambdaQueryWrapper<DisclosureData>()
                        .select(DisclosureData::getInstitutionId, DisclosureData::getCreateTime))
                .forEach(d -> {
                    if (d.getInstitutionId() != null) {
                        LocalDateTime t = d.getCreateTime();
                        LocalDateTime prev = lastDiscloseMap.get(d.getInstitutionId());
                        if (prev == null || (t != null && t.isAfter(prev))) {
                            lastDiscloseMap.put(d.getInstitutionId(), t);
                        }
                    }
                });
        // 最新批次结果
        CheckBatch batch = resolveBatch(batchId, null, null);
        Map<Long, CheckResult> resultMap = new HashMap<>();
        if (batch != null) {
            checkResultMapper.selectList(new LambdaQueryWrapper<CheckResult>()
                            .eq(CheckResult::getBatchId, batch.getId()))
                    .forEach(r -> resultMap.put(r.getOrgId(), r));
        }

        List<NotDisclosedVO> all = new ArrayList<>();
        for (SysInstitution org : orgs) {
            LocalDateTime last = lastDiscloseMap.get(org.getId());
            CheckResult r = resultMap.get(org.getId());
            String status;
            if (last == null) {
                status = "未披露";
            } else if (r != null && r.getStatus() != null && r.getStatus() == 3) {
                status = "异常(不合格)";
            } else if (r != null && r.getStatus() != null && r.getStatus() == 2) {
                status = "预警";
            } else {
                continue; // 已披露且合格，不纳入督办列表
            }
            NotDisclosedVO vo = new NotDisclosedVO();
            vo.setOrgId(org.getId());
            vo.setOrgName(org.getOrgName());
            vo.setCreditCode(org.getCreditCode());
            vo.setStatus(status);
            vo.setLastDiscloseTime(last);
            vo.setSuperviseStatus(0);
            all.add(vo);
        }

        // 督办状态：0 无督办 / 1 督办中 / 2 督办完成（取该机构最新一张督办单）
        Set<Long> orgIds = all.stream().map(NotDisclosedVO::getOrgId).collect(Collectors.toSet());
        if (!orgIds.isEmpty()) {
            Map<Long, OrgSupervise> latestOrderMap = new HashMap<>();
            orgSuperviseMapper.selectList(new LambdaQueryWrapper<OrgSupervise>()
                            .in(OrgSupervise::getOrgId, orgIds)
                            .orderByDesc(OrgSupervise::getId))
                    .forEach(o -> latestOrderMap.putIfAbsent(o.getOrgId(), o));
            for (NotDisclosedVO vo : all) {
                OrgSupervise order = latestOrderMap.get(vo.getOrgId());
                if (order != null) {
                    int sp = (order.getStatus() != null && order.getStatus() == 2) ? 2 : 1;
                    vo.setSuperviseStatus(sp);
                    // 督办已完成但仍无披露数据 → 仍显示异常
                    if (sp == 2 && vo.getLastDiscloseTime() == null) {
                        vo.setStatus("异常");
                    }
                }
            }
        }

        all.sort(Comparator.comparingInt((NotDisclosedVO v) -> severity(v.getStatus()))
                .thenComparing(NotDisclosedVO::getOrgId, Comparator.nullsLast(Comparator.naturalOrder())));

        // Java 分页
        int total = all.size();
        int from = Math.min((pageNum - 1) * pageSize, total);
        int to = Math.min(from + pageSize, total);
        return new PageResult<>(all.subList(from, to), (long) total);
    }

    // ==================== 内部辅助 ====================

    private int severity(String status) {
        if ("未披露".equals(status)) {
            return 0;
        }
        if ("异常(不合格)".equals(status)) {
            return 1;
        }
        return 2;
    }

    private List<SysInstitution> enabledOrgs() {
        return institutionMapper.selectList(new LambdaQueryWrapper<SysInstitution>()
                .eq(SysInstitution::getStatus, 1)
                .ne(SysInstitution::getId, 1L)
                .orderByAsc(SysInstitution::getId));
    }

    private CheckBatch resolveBatch(Long batchId, String startTime, String endTime) {
        if (batchId != null) {
            CheckBatch b = checkBatchMapper.selectById(batchId);
            if (b == null) {
                throw new BusinessException(400, "批次不存在");
            }
            return b;
        }
        LocalDateTime start = parseTime(startTime);
        LocalDateTime end = parseTime(endTime);
        LambdaQueryWrapper<CheckBatch> w = new LambdaQueryWrapper<CheckBatch>()
                .ge(start != null, CheckBatch::getFinishTime, start)
                .le(end != null, CheckBatch::getFinishTime, end)
                .orderByDesc(CheckBatch::getCreateTime)
                .orderByDesc(CheckBatch::getId)
                .last("LIMIT 1");
        List<CheckBatch> list = checkBatchMapper.selectList(w);
        return list.isEmpty() ? null : list.get(0);
    }

    private Map<Long, SysInstitution> orgMap(List<CheckResult> records) {
        Set<Long> ids = records.stream().map(CheckResult::getOrgId).collect(Collectors.toSet());
        Map<Long, SysInstitution> map = new HashMap<>();
        if (!ids.isEmpty()) {
            institutionMapper.selectBatchIds(ids).forEach(o -> map.put(o.getId(), o));
        }
        return map;
    }

    private Map<Long, String> batchNoMap(List<CheckResult> records) {
        Set<Long> ids = records.stream().map(CheckResult::getBatchId).collect(Collectors.toSet());
        Map<Long, String> map = new HashMap<>();
        if (!ids.isEmpty()) {
            checkBatchMapper.selectBatchIds(ids).forEach(b -> map.put(b.getId(), b.getBatchNo()));
        }
        return map;
    }

    private String templateName(Long templateId) {
        if (templateId == null) {
            return null;
        }
        SuperviseTemplate t = templateMapper.selectById(templateId);
        return t == null ? null : t.getName();
    }

    private int pct(int count, int total) {
        return total == 0 ? 0 : (int) Math.round(count * 100.0 / total);
    }

    private LocalDateTime parseTime(String s) {
        if (s == null || s.isBlank()) {
            return null;
        }
        String v = s.trim().replace("T", " ");
        try {
            return LocalDateTime.parse(v, DTF);
        } catch (Exception e) {
            try {
                return LocalDate.parse(v).atStartOfDay();
            } catch (Exception e2) {
                return null;
            }
        }
    }
}
