package org.wlw.info.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.util.StringUtils;
import org.wlw.info.common.BusinessException;
import org.wlw.info.common.LoginUser;
import org.wlw.info.common.UserContext;
import org.wlw.info.dto.CheckBatchDetailVO;
import org.wlw.info.dto.CheckBatchVO;
import org.wlw.info.dto.CheckIssueVO;
import org.wlw.info.dto.CheckLogVO;
import org.wlw.info.dto.CheckOverviewVO;
import org.wlw.info.dto.CheckResultVO;
import org.wlw.info.dto.CheckStartRequest;
import org.wlw.info.dto.CheckStartVO;
import org.wlw.info.dto.PageResult;
import org.wlw.info.dto.RuleHitStatVO;
import org.wlw.info.entity.CheckBatch;
import org.wlw.info.entity.CheckIssue;
import org.wlw.info.entity.CheckLog;
import org.wlw.info.entity.CheckResult;
import org.wlw.info.entity.DisclosureData;
import org.wlw.info.entity.DisclosureImportBatch;
import org.wlw.info.entity.SuperviseTemplate;
import org.wlw.info.entity.SuperviseTemplateField;
import org.wlw.info.entity.SysInstitution;
import org.wlw.info.mapper.CheckBatchMapper;
import org.wlw.info.mapper.CheckIssueMapper;
import org.wlw.info.mapper.CheckLogMapper;
import org.wlw.info.mapper.CheckResultMapper;
import org.wlw.info.mapper.DisclosureDataMapper;
import org.wlw.info.mapper.DisclosureImportBatchMapper;
import org.wlw.info.mapper.InstitutionMapper;
import org.wlw.info.mapper.SuperviseTemplateFieldMapper;
import org.wlw.info.mapper.SuperviseTemplateMapper;
import org.wlw.info.service.CheckEngineService;
import org.wlw.info.util.ScoreUtil;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import java.util.regex.Pattern;

/**
 * 合规检查引擎核心实现。
 *
 * <p>执行流程（定规则 → 报数据 → 查问题 → 算分 → 出结果）：
 * <ol>
 *   <li>定规则：读取模板动态字段（sys_template_field），每个字段派生「必填」/「格式」两类规则；</li>
 *   <li>报数据：读取披露数据（disclosure_data，其即引擎输入源），按机构分组取最新一条；</li>
 *   <li>查问题：逐机构逐规则校验，命中则记录 check_issue（含扣分与整改建议）；</li>
 *   <li>算分：基础 100 分按规则扣分，≥90 合格、70~89 预警、&lt;70 不合格；</li>
 *   <li>出结果：写 check_result，汇总批次统计更新 check_batch，记录 check_log。</li>
 * </ol>
 *
 * <p>课设为同步执行：批次先落库（进行中），引擎在事务内写完结果后回填状态；
 * 异常时结果事务回滚、批次标记失败并记 ERROR 日志。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CheckEngineServiceImpl implements CheckEngineService {

    private static final String REGULATOR = "REGULATOR";
    private static final String INSTITUTION_ADMIN = "INSTITUTION_ADMIN";

    private final CheckBatchMapper checkBatchMapper;
    private final CheckResultMapper checkResultMapper;
    private final CheckIssueMapper checkIssueMapper;
    private final CheckLogMapper checkLogMapper;
    private final SuperviseTemplateMapper templateMapper;
    private final SuperviseTemplateFieldMapper fieldMapper;
    private final InstitutionMapper institutionMapper;
    private final DisclosureDataMapper disclosureDataMapper;
    private final DisclosureImportBatchMapper importBatchMapper;
    private final ObjectMapper objectMapper;
    private final TransactionTemplate transactionTemplate;

    // ==================== 发起检查 ====================

    @Override
    public CheckStartVO start(CheckStartRequest request) {
        SuperviseTemplate template = templateMapper.selectById(request.getTemplateId());
        if (template == null) {
            throw new BusinessException(400, "模板不存在");
        }
        List<SuperviseTemplateField> fields = fieldMapper.selectList(
                new LambdaQueryWrapper<SuperviseTemplateField>()
                        .eq(SuperviseTemplateField::getTemplateId, template.getId())
                        .orderByAsc(SuperviseTemplateField::getSort)
                        .orderByAsc(SuperviseTemplateField::getId));
        if (fields.isEmpty()) {
            throw new BusinessException(400, "模板未配置字段，无法检查");
        }

        // 数据批次（可选溯源）：校验存在性与模板一致性
        Long dataBatchId = request.getDataBatchId();
        if (dataBatchId != null) {
            DisclosureImportBatch importBatch = importBatchMapper.selectById(dataBatchId);
            if (importBatch == null) {
                throw new BusinessException(400, "披露数据批次不存在");
            }
            if (importBatch.getTemplateId() != null && !importBatch.getTemplateId().equals(template.getId())) {
                throw new BusinessException(400, "披露数据批次与所选模板不一致");
            }
        }

        boolean orgScope = "ORG".equalsIgnoreCase(request.getScope());
        List<Long> orgIds = resolveOrgIds(request, template.getId(), orgScope);

        // 1. 先落批次（进行中）
        CheckBatch batch = new CheckBatch();
        batch.setBatchNo(generateBatchNo());
        batch.setTemplateId(template.getId());
        batch.setDataBatchId(dataBatchId);
        batch.setTriggerType(1);
        batch.setScope(orgScope ? 2 : 1);
        batch.setOrgId(orgScope ? resolveOrgId(request) : null);
        batch.setTotalCount(0);
        batch.setPassCount(0);
        batch.setWarnCount(0);
        batch.setFailCount(0);
        batch.setStatus(0);
        batch.setCostTime(0L);
        batch.setCreateBy(currentUsername());
        batch.setCreateTime(LocalDateTime.now());
        checkBatchMapper.insert(batch);

        long startMs = System.currentTimeMillis();
        try {
            // 2. 引擎执行（事务内原子写入结果 + 问题项；异常整体回滚）
            int[] counters = transactionTemplate.execute(
                    status -> doRunEngine(batch, template.getId(), orgIds, fields));

            // 3. 汇总批次统计，回填完成状态
            long cost = System.currentTimeMillis() - startMs;
            batch.setPassCount(counters[0]);
            batch.setWarnCount(counters[1]);
            batch.setFailCount(counters[2]);
            batch.setTotalCount(counters[0] + counters[1] + counters[2]);
            batch.setStatus(1);
            batch.setCostTime(cost);
            batch.setFinishTime(LocalDateTime.now());
            checkBatchMapper.updateById(batch);
            saveLog(batch.getId(), "INFO", String.format("合规检查完成，共%d家机构：合格%d/预警%d/不合格%d",
                    batch.getTotalCount(), batch.getPassCount(), batch.getWarnCount(), batch.getFailCount()), cost);

            return new CheckStartVO(batch.getId(), batch.getBatchNo(), batch.getTotalCount(),
                    batch.getPassCount(), batch.getWarnCount(), batch.getFailCount(), cost);
        } catch (Exception e) {
            // 4. 异常：结果已随事务回滚，批次标记失败并记 ERROR 日志
            long cost = System.currentTimeMillis() - startMs;
            batch.setStatus(2);
            batch.setCostTime(cost);
            batch.setFinishTime(LocalDateTime.now());
            checkBatchMapper.updateById(batch);
            saveLog(batch.getId(), "ERROR", "检查执行失败：" + e.getMessage(), cost);
            log.error("合规检查批次 {} 执行失败", batch.getBatchNo(), e);
            throw new BusinessException(500, "检查执行失败：" + e.getMessage());
        }
    }

    /** 解析被检查机构范围 */
    private List<Long> resolveOrgIds(CheckStartRequest request, Long templateId, boolean orgScope) {
        if (orgScope) {
            Long orgId = resolveOrgId(request);
            return orgId == null ? List.of() : List.of(orgId);
        }
        // 全量：模板下有披露数据的启用机构（排除监管总局 id=1）
        return disclosureDataMapper.selectList(new LambdaQueryWrapper<DisclosureData>()
                        .eq(DisclosureData::getTemplateId, templateId)
                        .select(DisclosureData::getInstitutionId))
                .stream()
                .map(DisclosureData::getInstitutionId)
                .filter(id -> id != null && id != 1L)
                .distinct()
                .sorted()
                .toList();
    }

    /** 范围=本机构时：优先取请求指定机构，其次当前登录人所属机构 */
    private Long resolveOrgId(CheckStartRequest request) {
        if (request.getOrgId() != null) {
            return request.getOrgId();
        }
        LoginUser user = currentUser();
        return user != null ? user.getInstitutionId() : null;
    }

    /** 引擎执行：逐机构逐规则校验，返回 [合格数, 预警数, 不合格数] */
    private int[] doRunEngine(CheckBatch batch, Long templateId, List<Long> orgIds,
                              List<SuperviseTemplateField> fields) {
        int pass = 0, warn = 0, fail = 0;
        for (Long orgId : orgIds) {
            DisclosureData data = latestData(templateId, orgId);
            if (data == null) {
                continue;
            }
            int status = checkOneOrg(batch, templateId, orgId, data, fields);
            if (status == ScoreUtil.STATUS_PASS) {
                pass++;
            } else if (status == ScoreUtil.STATUS_WARN) {
                warn++;
            } else {
                fail++;
            }
        }
        return new int[]{pass, warn, fail};
    }

    /** 单机构检查：算分定级并写结果 + 问题项 */
    private int checkOneOrg(CheckBatch batch, Long templateId, Long orgId, DisclosureData data,
                            List<SuperviseTemplateField> fields) {
        Map<String, Object> fieldData = data.getFieldData() == null ? Map.of() : data.getFieldData();

        List<CheckIssue> issues = new ArrayList<>();
        for (SuperviseTemplateField field : fields) {
            issues.addAll(checkField(field, fieldData));
        }

        int deduct = issues.stream().mapToInt(CheckIssue::getDeductScore).sum();
        int score = ScoreUtil.clamp(ScoreUtil.BASE_SCORE - deduct);
        int status = ScoreUtil.level(score);

        CheckResult result = new CheckResult();
        result.setBatchId(batch.getId());
        result.setOrgId(orgId);
        result.setTemplateId(templateId);
        result.setScore(score);
        result.setStatus(status);
        result.setIssueCount(issues.size());
        result.setDataSnapshot(toJson(fieldData));
        result.setCreateTime(LocalDateTime.now());
        checkResultMapper.insert(result);

        for (CheckIssue issue : issues) {
            issue.setResultId(result.getId());
            issue.setCreateTime(LocalDateTime.now());
            checkIssueMapper.insert(issue);
        }
        return status;
    }

    /** 逐字段校验：必填 + 格式，返回命中的问题项 */
    private List<CheckIssue> checkField(SuperviseTemplateField field, Map<String, Object> fieldData) {
        List<CheckIssue> issues = new ArrayList<>();
        String raw = valueToString(fieldData.get(field.getFieldName()));
        boolean empty = raw == null || raw.isBlank();

        // 必填校验
        if (Integer.valueOf(1).equals(field.getRequired()) && empty) {
            issues.add(buildIssue(field, "必填校验",
                    "字段「" + field.getFieldName() + "」为必填项",
                    raw, "非空", ScoreUtil.REQUIRED_MISS_DEDUCT,
                    "请补充「" + field.getFieldName() + "」的披露数据"));
        }
        // 格式校验（有值才校验格式）
        if (!empty && StringUtils.hasText(field.getFormatRule())
                && !matchesFormat(raw, field.getFieldType(), field.getFormatRule())) {
            issues.add(buildIssue(field, "格式校验",
                    "字段「" + field.getFieldName() + "」格式不符合规范",
                    raw, field.getFormatRule(), ScoreUtil.FORMAT_ERROR_DEDUCT,
                    "请按「" + field.getFormatRule() + "」格式修正「" + field.getFieldName() + "」"));
        }
        return issues;
    }

    private CheckIssue buildIssue(SuperviseTemplateField field, String ruleType, String ruleDesc,
                                  String actualValue, String expectedValue, int deductScore, String suggestion) {
        CheckIssue issue = new CheckIssue();
        issue.setRuleId(field.getId());
        issue.setRuleName(field.getFieldName() + ruleType);
        issue.setFieldName(field.getFieldName());
        issue.setRuleDesc(ruleDesc);
        issue.setActualValue(actualValue);
        issue.setExpectedValue(expectedValue);
        issue.setDeductScore(deductScore);
        issue.setSuggestion(suggestion);
        return issue;
    }

    /** 取机构在模板下的最新一条披露数据 */
    private DisclosureData latestData(Long templateId, Long orgId) {
        List<DisclosureData> rows = disclosureDataMapper.selectList(new LambdaQueryWrapper<DisclosureData>()
                .eq(DisclosureData::getTemplateId, templateId)
                .eq(DisclosureData::getInstitutionId, orgId)
                .orderByDesc(DisclosureData::getCreateTime)
                .orderByDesc(DisclosureData::getId)
                .last("LIMIT 1"));
        return rows.isEmpty() ? null : rows.get(0);
    }

    // ==================== 查询 ====================

    @Override
    public PageResult<CheckBatchVO> batchList(Integer pageNum, Integer pageSize,
                                              String batchNo, String templateName, Integer status) {
        LambdaQueryWrapper<CheckBatch> wrapper = new LambdaQueryWrapper<>();
        wrapper.like(StringUtils.hasText(batchNo), CheckBatch::getBatchNo, batchNo);
        if (StringUtils.hasText(templateName)) {
            List<Long> tids = templateMapper.selectList(new LambdaQueryWrapper<SuperviseTemplate>()
                            .like(SuperviseTemplate::getName, templateName))
                    .stream().map(SuperviseTemplate::getId).toList();
            if (tids.isEmpty()) {
                return new PageResult<>(List.of(), 0L);
            }
            wrapper.in(CheckBatch::getTemplateId, tids);
        }
        wrapper.eq(status != null, CheckBatch::getStatus, status);
        applyOrgScope(wrapper);
        wrapper.orderByDesc(CheckBatch::getCreateTime).orderByDesc(CheckBatch::getId);

        Page<CheckBatch> page = checkBatchMapper.selectPage(new Page<>(pageNum, pageSize), wrapper);
        List<CheckBatchVO> list = page.getRecords().stream().map(this::toBatchVO).toList();
        return new PageResult<>(list, page.getTotal());
    }

    @Override
    public CheckBatchDetailVO batchDetail(Long batchId, Integer pageNum, Integer pageSize) {
        CheckBatch batch = checkBatchMapper.selectById(batchId);
        if (batch == null) {
            throw new BusinessException(400, "批次不存在");
        }
        if (isInstitutionAdmin() && !hasOrgResult(batchId, currentOrgId())) {
            throw new BusinessException(403, "无权查看该批次");
        }

        LambdaQueryWrapper<CheckResult> wrapper = new LambdaQueryWrapper<CheckResult>()
                .eq(CheckResult::getBatchId, batchId);
        if (isInstitutionAdmin()) {
            wrapper.eq(CheckResult::getOrgId, currentOrgId());
        }
        wrapper.orderByDesc(CheckResult::getScore).orderByAsc(CheckResult::getId);
        Page<CheckResult> page = checkResultMapper.selectPage(new Page<>(pageNum, pageSize), wrapper);
        List<CheckResultVO> list = page.getRecords().stream().map(this::toResultVO).toList();

        CheckBatchDetailVO vo = new CheckBatchDetailVO();
        vo.setBatch(toBatchVO(batch));
        vo.setResults(new PageResult<>(list, page.getTotal()));
        return vo;
    }

    @Override
    public List<CheckIssueVO> resultIssues(Long resultId) {
        CheckResult result = checkResultMapper.selectById(resultId);
        if (result == null) {
            throw new BusinessException(400, "检查结果不存在");
        }
        if (isInstitutionAdmin() && !result.getOrgId().equals(currentOrgId())) {
            throw new BusinessException(403, "无权查看该机构结果");
        }
        List<CheckIssue> issues = checkIssueMapper.selectList(new LambdaQueryWrapper<CheckIssue>()
                .eq(CheckIssue::getResultId, resultId)
                .orderByAsc(CheckIssue::getId));
        return issues.stream().map(this::toIssueVO).toList();
    }

    @Override
    public List<RuleHitStatVO> ruleHitStats(Long batchId, Integer topN) {
        CheckBatch batch = checkBatchMapper.selectById(batchId);
        if (batch == null) {
            throw new BusinessException(400, "批次不存在");
        }
        int total = batch.getTotalCount() == null ? 0 : batch.getTotalCount();
        List<RuleHitStatVO> stats = checkIssueMapper.selectHitStats(batchId, topN);
        for (RuleHitStatVO s : stats) {
            s.setTemplateName(templateName(batch.getTemplateId()));
            s.setTotalCount(total);
            s.setHitRate(total <= 0 ? 0 : (int) Math.round(s.getHitCount() * 100.0 / total));
            s.setHitOrgs(checkIssueMapper.selectHitOrgNames(batchId, s.getRuleName()));
        }
        return stats;
    }

    @Override
    public PageResult<CheckLogVO> logList(Long batchId, Integer pageNum, Integer pageSize) {
        LambdaQueryWrapper<CheckLog> wrapper = new LambdaQueryWrapper<CheckLog>()
                .eq(batchId != null, CheckLog::getBatchId, batchId)
                .orderByDesc(CheckLog::getId);
        Page<CheckLog> page = checkLogMapper.selectPage(new Page<>(pageNum, pageSize), wrapper);

        List<Long> batchIds = page.getRecords().stream().map(CheckLog::getBatchId).distinct().toList();
        Map<Long, String> batchNoMap = new java.util.HashMap<>();
        if (!batchIds.isEmpty()) {
            checkBatchMapper.selectBatchIds(batchIds).forEach(b -> batchNoMap.put(b.getId(), b.getBatchNo()));
        }
        List<CheckLogVO> list = page.getRecords().stream().map(l -> {
            CheckLogVO vo = new CheckLogVO();
            vo.setId(l.getId());
            vo.setBatchId(l.getBatchId());
            vo.setBatchNo(batchNoMap.get(l.getBatchId()));
            vo.setLevel(l.getLevel());
            vo.setMessage(l.getMessage());
            vo.setCostTime(l.getCostTime());
            vo.setCreateTime(l.getCreateTime());
            return vo;
        }).toList();
        return new PageResult<>(list, page.getTotal());
    }

    @Override
    public CheckOverviewVO overview() {
        CheckOverviewVO vo = new CheckOverviewVO();
        vo.setTotalBatches(countVisibleBatches());
        CheckBatch latest = latestVisibleBatch();
        if (latest == null) {
            vo.setInstitutionCount(0);
            vo.setPassCount(0);
            vo.setWarnCount(0);
            vo.setFailCount(0);
            vo.setPassRate(0);
            return vo;
        }
        vo.setLatestBatchId(latest.getId());
        vo.setLatestBatchNo(latest.getBatchNo());

        if (isInstitutionAdmin()) {
            // 机构管理员：只看本机构在该批次的结果
            CheckResult r = checkResultMapper.selectOne(new LambdaQueryWrapper<CheckResult>()
                    .eq(CheckResult::getBatchId, latest.getId())
                    .eq(CheckResult::getOrgId, currentOrgId()));
            vo.setInstitutionCount(1);
            vo.setPassCount(r != null && r.getStatus() == ScoreUtil.STATUS_PASS ? 1 : 0);
            vo.setWarnCount(r != null && r.getStatus() == ScoreUtil.STATUS_WARN ? 1 : 0);
            vo.setFailCount(r != null && r.getStatus() == ScoreUtil.STATUS_FAIL ? 1 : 0);
        } else {
            vo.setInstitutionCount(latest.getTotalCount());
            vo.setPassCount(latest.getPassCount());
            vo.setWarnCount(latest.getWarnCount());
            vo.setFailCount(latest.getFailCount());
        }
        int total = vo.getInstitutionCount() == null ? 0 : vo.getInstitutionCount();
        vo.setPassRate(total <= 0 ? 0 : (int) Math.round(vo.getPassCount() * 100.0 / total));
        return vo;
    }

    // ==================== 权限/范围辅助 ====================

    /** 机构管理员：仅返回其参与过的批次ID；监管员返回 null（代表全部） */
    private List<Long> visibleBatchIds() {
        if (!isInstitutionAdmin()) {
            return null;
        }
        return checkResultMapper.selectList(new LambdaQueryWrapper<CheckResult>()
                        .eq(CheckResult::getOrgId, currentOrgId())
                        .select(CheckResult::getBatchId))
                .stream().map(CheckResult::getBatchId).distinct().toList();
    }

    private void applyOrgScope(LambdaQueryWrapper<CheckBatch> wrapper) {
        List<Long> ids = visibleBatchIds();
        if (ids == null) {
            return;
        }
        if (ids.isEmpty()) {
            wrapper.eq(CheckBatch::getId, -1L);
        } else {
            wrapper.in(CheckBatch::getId, ids);
        }
    }

    private long countVisibleBatches() {
        List<Long> ids = visibleBatchIds();
        if (ids == null) {
            return checkBatchMapper.selectCount(null);
        }
        return ids.size();
    }

    private CheckBatch latestVisibleBatch() {
        LambdaQueryWrapper<CheckBatch> wrapper = new LambdaQueryWrapper<CheckBatch>()
                .orderByDesc(CheckBatch::getCreateTime)
                .orderByDesc(CheckBatch::getId)
                .last("LIMIT 1");
        List<Long> ids = visibleBatchIds();
        if (ids != null) {
            if (ids.isEmpty()) {
                return null;
            }
            wrapper.in(CheckBatch::getId, ids);
        }
        List<CheckBatch> list = checkBatchMapper.selectList(wrapper);
        return list.isEmpty() ? null : list.get(0);
    }

    private boolean hasOrgResult(Long batchId, Long orgId) {
        if (orgId == null) {
            return false;
        }
        return checkResultMapper.selectCount(new LambdaQueryWrapper<CheckResult>()
                .eq(CheckResult::getBatchId, batchId)
                .eq(CheckResult::getOrgId, orgId)) > 0;
    }

    private void saveLog(Long batchId, String level, String message, Long costTime) {
        CheckLog logEntry = new CheckLog();
        logEntry.setBatchId(batchId);
        logEntry.setLevel(level);
        logEntry.setMessage(message);
        logEntry.setCostTime(costTime);
        logEntry.setCreateTime(LocalDateTime.now());
        checkLogMapper.insert(logEntry);
    }

    // ==================== VO 映射 ====================

    private CheckBatchVO toBatchVO(CheckBatch b) {
        CheckBatchVO vo = new CheckBatchVO();
        vo.setId(b.getId());
        vo.setBatchNo(b.getBatchNo());
        vo.setTemplateId(b.getTemplateId());
        vo.setTemplateName(templateName(b.getTemplateId()));
        vo.setDataBatchId(b.getDataBatchId());
        vo.setDataBatchNo(importBatchNo(b.getDataBatchId()));
        vo.setTriggerType(b.getTriggerType());
        vo.setScope(b.getScope());
        vo.setOrgId(b.getOrgId());
        vo.setOrgName(orgName(b.getOrgId()));
        vo.setTotalCount(b.getTotalCount());
        vo.setPassCount(b.getPassCount());
        vo.setWarnCount(b.getWarnCount());
        vo.setFailCount(b.getFailCount());
        vo.setStatus(b.getStatus());
        vo.setCostTime(b.getCostTime());
        vo.setCreateBy(b.getCreateBy());
        vo.setCreateTime(b.getCreateTime());
        vo.setFinishTime(b.getFinishTime());
        return vo;
    }

    private CheckResultVO toResultVO(CheckResult r) {
        CheckResultVO vo = new CheckResultVO();
        vo.setId(r.getId());
        vo.setBatchId(r.getBatchId());
        vo.setOrgId(r.getOrgId());
        vo.setOrgName(orgName(r.getOrgId()));
        vo.setTemplateId(r.getTemplateId());
        vo.setTemplateName(templateName(r.getTemplateId()));
        vo.setScore(r.getScore());
        vo.setStatus(r.getStatus());
        vo.setIssueCount(r.getIssueCount());
        vo.setCreateTime(r.getCreateTime());
        return vo;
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

    // ==================== 通用辅助 ====================

    private String templateName(Long id) {
        if (id == null) {
            return null;
        }
        SuperviseTemplate t = templateMapper.selectById(id);
        return t == null ? null : t.getName();
    }

    private String orgName(Long id) {
        if (id == null) {
            return null;
        }
        SysInstitution o = institutionMapper.selectById(id);
        return o == null ? null : o.getOrgName();
    }

    private String importBatchNo(Long id) {
        if (id == null) {
            return null;
        }
        DisclosureImportBatch b = importBatchMapper.selectById(id);
        return b == null ? null : b.getBatchNo();
    }

    private String generateBatchNo() {
        return "ENG" + DateTimeFormatter.ofPattern("yyyyMMddHHmmss").format(LocalDateTime.now())
                + String.format("%04d", ThreadLocalRandom.current().nextInt(10000));
    }

    private String toJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception e) {
            return null;
        }
    }

    private String valueToString(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof String s) {
            return s;
        }
        return String.valueOf(value);
    }

    /** 格式校验：优先按正则，其次按字段类型基础校验 */
    private boolean matchesFormat(String raw, String fieldType, String formatRule) {
        if (isRegex(formatRule)) {
            return Pattern.matches(formatRule, raw);
        }
        String type = fieldType == null ? "TEXT" : fieldType.toUpperCase();
        return switch (type) {
            case "NUMBER" -> isNumeric(raw);
            case "PERCENT" -> isPercent(raw);
            case "DATE" -> isDate(raw, formatRule);
            case "PHONE" -> Pattern.matches("^1\\d{10}$", raw);
            case "EMAIL" -> raw.contains("@");
            case "URL" -> raw.startsWith("http");
            default -> true;
        };
    }

    private boolean isRegex(String rule) {
        return rule.startsWith("^") || rule.contains("\\d") || rule.contains("[") || rule.contains("|");
    }

    private boolean isNumeric(String raw) {
        try {
            new BigDecimal(raw.trim());
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private boolean isPercent(String raw) {
        try {
            new BigDecimal(raw.trim().replace("%", ""));
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private boolean isDate(String raw, String rule) {
        try {
            if (StringUtils.hasText(rule) && !isRegex(rule)) {
                DateTimeFormatter.ofPattern(rule).parse(raw);
            } else {
                LocalDate.parse(raw);
            }
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    // ==================== 登录态辅助 ====================

    private LoginUser currentUser() {
        return UserContext.get();
    }

    private boolean isRegulator() {
        LoginUser u = currentUser();
        return u != null && REGULATOR.equals(u.getRole());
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
