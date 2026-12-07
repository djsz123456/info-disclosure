package org.wlw.info.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.wlw.info.common.BusinessException;
import org.wlw.info.common.LoginUser;
import org.wlw.info.common.UserContext;
import org.wlw.info.dto.CheckIssueVO;
import org.wlw.info.dto.PageResult;
import org.wlw.info.dto.ReportListVO;
import org.wlw.info.dto.ReportMetricsVO;
import org.wlw.info.dto.ReportPreviewVO;
import org.wlw.info.dto.ReportQuery;
import org.wlw.info.dto.ReportResultVO;
import org.wlw.info.entity.CheckBatch;
import org.wlw.info.entity.CheckIssue;
import org.wlw.info.entity.CheckReportRecord;
import org.wlw.info.entity.CheckResult;
import org.wlw.info.entity.SuperviseTemplate;
import org.wlw.info.entity.SysInstitution;
import org.wlw.info.mapper.CheckBatchMapper;
import org.wlw.info.mapper.CheckIssueMapper;
import org.wlw.info.mapper.CheckReportRecordMapper;
import org.wlw.info.mapper.CheckResultMapper;
import org.wlw.info.mapper.InstitutionMapper;
import org.wlw.info.mapper.SuperviseTemplateMapper;
import org.wlw.info.service.ReportService;
import org.wlw.info.util.ReportExportUtil;

import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 合规结果输出实现。
 *
 * <p>闭环：查询 → 概览（指标）→ 列表 → 预览 → 导出；只读聚合引擎结果，不重复执行检查。</p>
 * <p>权限：监管员全量 + 汇总导出；机构管理员仅本机构（SQL 加 org_id 条件）+ 单机构导出。</p>
 */
@Service
@RequiredArgsConstructor
public class ReportServiceImpl implements ReportService {

    private static final String INSTITUTION_ADMIN = "INSTITUTION_ADMIN";
    private static final DateTimeFormatter DTF = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final CheckResultMapper checkResultMapper;
    private final CheckBatchMapper checkBatchMapper;
    private final CheckIssueMapper checkIssueMapper;
    private final InstitutionMapper institutionMapper;
    private final SuperviseTemplateMapper templateMapper;
    private final CheckReportRecordMapper reportRecordMapper;

    // ==================== 列表 + 指标 ====================

    @Override
    public ReportListVO list(ReportQuery query, Integer pageNum, Integer pageSize) {
        // 指标：按过滤条件全量统计（不分页）
        List<CheckResult> all = checkResultMapper.selectList(
                buildWrapper(query).select(CheckResult::getScore, CheckResult::getStatus));
        ReportMetricsVO metrics = computeMetrics(all);

        // 分页
        Page<CheckResult> page = checkResultMapper.selectPage(new Page<>(pageNum, pageSize), buildWrapper(query));
        List<ReportResultVO> rows = enrich(page.getRecords());

        ReportListVO vo = new ReportListVO();
        vo.setMetrics(metrics);
        vo.setPage(new PageResult<>(rows, page.getTotal()));
        return vo;
    }

    // ==================== 预览 ====================

    @Override
    public ReportPreviewVO preview(Long resultId) {
        CheckResult result = checkResultMapper.selectById(resultId);
        if (result == null) {
            throw new BusinessException(400, "检查结果不存在");
        }
        if (isInstitutionAdmin() && !result.getOrgId().equals(currentOrgId())) {
            throw new BusinessException(403, "无权查看该机构报告");
        }

        CheckBatch batch = checkBatchMapper.selectById(result.getBatchId());
        SysInstitution org = institutionMapper.selectById(result.getOrgId());
        SuperviseTemplate template = templateMapper.selectById(result.getTemplateId());

        List<CheckIssueVO> issues = checkIssueMapper.selectList(new LambdaQueryWrapper<CheckIssue>()
                        .eq(CheckIssue::getResultId, resultId)
                        .orderByAsc(CheckIssue::getId))
                .stream().map(this::toIssueVO).toList();

        ReportPreviewVO vo = new ReportPreviewVO();
        vo.setBatchNo(batch == null ? null : batch.getBatchNo());
        vo.setOrgName(org == null ? null : org.getOrgName());
        vo.setCreditCode(org == null ? null : org.getCreditCode());
        vo.setTemplateName(template == null ? null : template.getName());
        vo.setCheckTime(batch == null ? result.getCreateTime() : batch.getFinishTime());
        vo.setScore(result.getScore());
        vo.setStatus(result.getStatus());
        vo.setIssueCount(result.getIssueCount());
        vo.setTotalCount(batch == null ? null : batch.getTotalCount());
        vo.setIssues(issues);
        return vo;
    }

    // ==================== 导出 ====================

    @Override
    public void export(Long batchId, Long orgId, HttpServletResponse response) {
        Long effectiveOrgId = isInstitutionAdmin() ? currentOrgId() : orgId;

        try {
            if (effectiveOrgId != null) {
                // 单机构报告导出
                ReportPreviewVO preview = previewByOrg(batchId, effectiveOrgId);
                String fileName = "合规报告_" + preview.getOrgName() + "_" + preview.getBatchNo() + ".xlsx";
                ReportExportUtil.writeDetail(response, fileName, preview);
                saveRecord(batchId, effectiveOrgId, "DETAIL", fileName);
            } else {
                // 汇总导出（监管员）
                Long targetBatchId = batchId != null ? batchId : latestBatchId();
                if (targetBatchId == null) {
                    throw new BusinessException(400, "暂无批次可导出");
                }
                CheckBatch batch = checkBatchMapper.selectById(targetBatchId);
                List<ReportResultVO> rows = resultsOfBatch(targetBatchId);
                String fileName = "合规结果汇总_" + (batch == null ? targetBatchId : batch.getBatchNo()) + ".xlsx";
                ReportExportUtil.writeSummary(response, fileName, rows);
                saveRecord(targetBatchId, null, "SUMMARY", fileName);
            }
        } catch (BusinessException e) {
            throw e;
        } catch (IOException e) {
            throw new BusinessException(500, "导出失败：" + e.getMessage());
        }
    }

    // ==================== 内部辅助 ====================

    private ReportPreviewVO previewByOrg(Long batchId, Long orgId) {
        CheckResult result = checkResultMapper.selectOne(new LambdaQueryWrapper<CheckResult>()
                .eq(batchId != null, CheckResult::getBatchId, batchId)
                .eq(CheckResult::getOrgId, orgId)
                .orderByDesc(CheckResult::getId)
                .last("LIMIT 1"));
        if (result == null) {
            throw new BusinessException(400, "该批次下无此机构结果");
        }
        return preview(result.getId());
    }

    private List<ReportResultVO> resultsOfBatch(Long batchId) {
        List<CheckResult> list = checkResultMapper.selectList(new LambdaQueryWrapper<CheckResult>()
                .eq(CheckResult::getBatchId, batchId)
                .orderByDesc(CheckResult::getScore)
                .orderByAsc(CheckResult::getId));
        return enrich(list);
    }

    private Long latestBatchId() {
        List<CheckBatch> list = checkBatchMapper.selectList(new LambdaQueryWrapper<CheckBatch>()
                .orderByDesc(CheckBatch::getCreateTime)
                .orderByDesc(CheckBatch::getId)
                .last("LIMIT 1"));
        return list.isEmpty() ? null : list.get(0).getId();
    }

    private void saveRecord(Long batchId, Long orgId, String reportType, String fileName) {
        CheckReportRecord record = new CheckReportRecord();
        record.setBatchId(batchId);
        record.setOrgId(orgId);
        record.setReportType(reportType);
        record.setFilePath(fileName);
        record.setCreateBy(currentUsername());
        record.setCreateTime(LocalDateTime.now());
        reportRecordMapper.insert(record);
    }

    private LambdaQueryWrapper<CheckResult> buildWrapper(ReportQuery q) {
        LambdaQueryWrapper<CheckResult> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(q.getBatchId() != null, CheckResult::getBatchId, q.getBatchId());
        wrapper.eq(q.getTemplateId() != null, CheckResult::getTemplateId, q.getTemplateId());
        wrapper.eq(q.getStatus() != null, CheckResult::getStatus, q.getStatus());

        // 机构范围：机构管理员强制本机构；监管员可按机构名称模糊过滤
        if (isInstitutionAdmin()) {
            wrapper.eq(CheckResult::getOrgId, currentOrgId());
        } else if (StringUtils.hasText(q.getOrgName())) {
            List<Long> orgIds = institutionMapper.selectList(new LambdaQueryWrapper<SysInstitution>()
                            .like(SysInstitution::getOrgName, q.getOrgName())
                            .select(SysInstitution::getId))
                    .stream().map(SysInstitution::getId).toList();
            if (orgIds.isEmpty()) {
                wrapper.eq(CheckResult::getOrgId, -1L);
            } else {
                wrapper.in(CheckResult::getOrgId, orgIds);
            }
        }

        // 时间范围：按批次完成时间过滤
        if (StringUtils.hasText(q.getStartTime()) || StringUtils.hasText(q.getEndTime())) {
            LocalDateTime start = parseTime(q.getStartTime());
            LocalDateTime end = parseTime(q.getEndTime());
            LambdaQueryWrapper<CheckBatch> bw = new LambdaQueryWrapper<CheckBatch>();
            bw.ge(start != null, CheckBatch::getFinishTime, start);
            bw.le(end != null, CheckBatch::getFinishTime, end);
            bw.select(CheckBatch::getId);
            List<Long> batchIds = checkBatchMapper.selectList(bw).stream().map(CheckBatch::getId).toList();
            if (batchIds.isEmpty()) {
                wrapper.eq(CheckResult::getBatchId, -1L);
            } else {
                wrapper.in(CheckResult::getBatchId, batchIds);
            }
        }

        wrapper.orderByDesc(CheckResult::getId);
        return wrapper;
    }

    private ReportMetricsVO computeMetrics(List<CheckResult> all) {
        int total = all.size();
        int pass = 0, warn = 0, fail = 0;
        long scoreSum = 0;
        for (CheckResult r : all) {
            int status = r.getStatus() == null ? 0 : r.getStatus();
            if (status == 1) {
                pass++;
            } else if (status == 2) {
                warn++;
            } else if (status == 3) {
                fail++;
            }
            scoreSum += r.getScore() == null ? 0 : r.getScore();
        }
        ReportMetricsVO m = new ReportMetricsVO();
        m.setTotalCount(total);
        m.setPassRate(pct(pass, total));
        m.setWarnRate(pct(warn, total));
        m.setFailRate(pct(fail, total));
        m.setAvgScore(total == 0 ? 0D : Math.round(scoreSum * 10.0 / total) / 10.0);
        return m;
    }

    private int pct(int count, int total) {
        return total == 0 ? 0 : (int) Math.round(count * 100.0 / total);
    }

    /** 列表行聚合富化：批量取批次/机构/模板信息，避免 N+1 */
    private List<ReportResultVO> enrich(List<CheckResult> records) {
        Set<Long> batchIds = records.stream().map(CheckResult::getBatchId).collect(Collectors.toSet());
        Set<Long> orgIds = records.stream().map(CheckResult::getOrgId).collect(Collectors.toSet());
        Set<Long> templateIds = records.stream().map(CheckResult::getTemplateId).collect(Collectors.toSet());

        Map<Long, CheckBatch> batchMap = new HashMap<>();
        Map<Long, String> orgMap = new HashMap<>();
        Map<Long, String> templateMap = new HashMap<>();
        if (!batchIds.isEmpty()) {
            checkBatchMapper.selectBatchIds(batchIds).forEach(b -> batchMap.put(b.getId(), b));
        }
        if (!orgIds.isEmpty()) {
            institutionMapper.selectBatchIds(orgIds).forEach(o -> orgMap.put(o.getId(), o.getOrgName()));
        }
        if (!templateIds.isEmpty()) {
            templateMapper.selectBatchIds(templateIds).forEach(t -> templateMap.put(t.getId(), t.getName()));
        }

        return records.stream().map(r -> {
            CheckBatch b = batchMap.get(r.getBatchId());
            ReportResultVO vo = new ReportResultVO();
            vo.setResultId(r.getId());
            vo.setBatchId(r.getBatchId());
            vo.setBatchNo(b == null ? null : b.getBatchNo());
            vo.setOrgId(r.getOrgId());
            vo.setOrgName(orgMap.get(r.getOrgId()));
            vo.setTemplateId(r.getTemplateId());
            vo.setTemplateName(templateMap.get(r.getTemplateId()));
            vo.setScore(r.getScore());
            vo.setStatus(r.getStatus());
            vo.setIssueCount(r.getIssueCount());
            vo.setCheckTime(b != null && b.getFinishTime() != null ? b.getFinishTime() : r.getCreateTime());
            return vo;
        }).toList();
    }

    private CheckIssueVO toIssueVO(CheckIssue i) {
        CheckIssueVO vo = new CheckIssueVO();
        vo.setId(i.getId());
        vo.setResultId(i.getResultId());
        vo.setRuleId(i.getRuleId());
        vo.setRuleName(i.getRuleName());
        vo.setFieldName(i.getFieldName());
        vo.setRuleDesc(i.getRuleDesc());
        vo.setActualValue(i.getActualValue());
        vo.setExpectedValue(i.getExpectedValue());
        vo.setDeductScore(i.getDeductScore());
        vo.setSuggestion(i.getSuggestion());
        vo.setCreateTime(i.getCreateTime());
        return vo;
    }

    private LocalDateTime parseTime(String s) {
        if (!StringUtils.hasText(s)) {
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

    // ==================== 登录态辅助 ====================

    private LoginUser currentUser() {
        return UserContext.get();
    }

    private boolean isInstitutionAdmin() {
        LoginUser u = currentUser();
        return u != null && INSTITUTION_ADMIN.equals(u.getRole());
    }

    private String currentUsername() {
        LoginUser u = currentUser();
        return u != null ? u.getUsername() : "unknown";
    }

    private Long currentOrgId() {
        LoginUser u = currentUser();
        return u != null ? u.getInstitutionId() : null;
    }
}
