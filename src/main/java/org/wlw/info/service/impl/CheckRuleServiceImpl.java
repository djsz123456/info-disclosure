package org.wlw.info.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.wlw.info.common.BusinessException;
import org.wlw.info.dto.CheckExecuteRequest;
import org.wlw.info.dto.CheckRuleVO;
import org.wlw.info.dto.PageResult;
import org.wlw.info.entity.CheckRule;
import org.wlw.info.entity.SuperviseTemplate;
import org.wlw.info.entity.SuperviseTemplateField;
import org.wlw.info.entity.SysInstitution;
import org.wlw.info.mapper.CheckRuleMapper;
import org.wlw.info.mapper.InstitutionMapper;
import org.wlw.info.mapper.SuperviseTemplateFieldMapper;
import org.wlw.info.mapper.SuperviseTemplateMapper;
import org.wlw.info.service.CheckRuleService;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 合规检查结果业务实现
 *
 * <p>「执行检查」通过模拟引擎：读取模板动态字段 → 逐字段模拟「是否填报」与「格式是否合规」
 * → 计算必填率、格式率、得分，并生成备注（缺失字段 / 格式错误）。</p>
 */
@Service
@RequiredArgsConstructor
public class CheckRuleServiceImpl extends ServiceImpl<CheckRuleMapper, CheckRule>
        implements CheckRuleService {

    private final SuperviseTemplateMapper templateMapper;
    private final SuperviseTemplateFieldMapper fieldMapper;
    private final InstitutionMapper institutionMapper;

    @Override
    public PageResult<CheckRuleVO> list(Integer pageNum, Integer pageSize, String templateName, Long institutionId, Integer status) {
        LambdaQueryWrapper<CheckRule> wrapper = new LambdaQueryWrapper<>();
        // 模板名称模糊：先按名称定位模板ID，再过滤
        if (StringUtils.hasText(templateName)) {
            List<Long> tids = templateMapper.selectList(new LambdaQueryWrapper<SuperviseTemplate>()
                            .like(SuperviseTemplate::getName, templateName))
                    .stream().map(SuperviseTemplate::getId).toList();
            if (tids.isEmpty()) {
                return new PageResult<>(List.of(), 0L);
            }
            wrapper.in(CheckRule::getTemplateId, tids);
        }
        wrapper.eq(institutionId != null, CheckRule::getInstitutionId, institutionId);
        wrapper.eq(status != null, CheckRule::getStatus, status);
        wrapper.orderByDesc(CheckRule::getCheckTime).orderByDesc(CheckRule::getId);

        Page<CheckRule> page = page(new Page<>(pageNum, pageSize), wrapper);

        // 批量取模板名称，避免 N+1
        Set<Long> tids = page.getRecords().stream().map(CheckRule::getTemplateId).collect(Collectors.toSet());
        Map<Long, String> nameMap = new HashMap<>();
        if (!tids.isEmpty()) {
            templateMapper.selectBatchIds(tids).forEach(t -> nameMap.put(t.getId(), t.getName()));
        }

        List<CheckRuleVO> list = page.getRecords().stream().map(r -> toVO(r, nameMap.get(r.getTemplateId()))).toList();
        return new PageResult<>(list, page.getTotal());
    }

    @Override
    public CheckRuleVO detail(Long id) {
        CheckRule r = getById(id);
        if (r == null) {
            throw new BusinessException(400, "检查记录不存在");
        }
        SuperviseTemplate t = templateMapper.selectById(r.getTemplateId());
        return toVO(r, t == null ? null : t.getName());
    }

    @Override
    public CheckRuleVO execute(CheckExecuteRequest request, String operator) {
        SuperviseTemplate template = templateMapper.selectById(request.getTemplateId());
        if (template == null) {
            throw new BusinessException(400, "模板不存在");
        }
        SysInstitution institution = institutionMapper.selectById(request.getInstitutionId());
        if (institution == null) {
            throw new BusinessException(400, "机构不存在");
        }
        List<SuperviseTemplateField> fields = fieldMapper.selectList(
                new LambdaQueryWrapper<SuperviseTemplateField>()
                        .eq(SuperviseTemplateField::getTemplateId, template.getId())
                        .orderByAsc(SuperviseTemplateField::getSort)
                        .orderByAsc(SuperviseTemplateField::getId));
        if (fields.isEmpty()) {
            throw new BusinessException(400, "模板未配置字段，无法检查");
        }

        // ===== 模拟合规检查引擎 =====
        CheckRule result = simulate(template, fields, request.getInstitutionId(), operator);
        save(result);

        return toVO(result, template.getName());
    }

    @Override
    public void delete(Long id) {
        if (getById(id) == null) {
            throw new BusinessException(400, "检查记录不存在");
        }
        removeById(id);
    }

    @Override
    public List<SysInstitution> institutions() {
        return institutionMapper.selectList(new LambdaQueryWrapper<SysInstitution>()
                .eq(SysInstitution::getStatus, 1)
                .orderByAsc(SysInstitution::getId));
    }

    /**
     * 模拟合规检查：确定性伪随机（同一模板+机构结果稳定，便于演示）。
     * 得分 = 必填率 * 50% + 格式率 * 50%。
     */
    private CheckRule simulate(SuperviseTemplate template, List<SuperviseTemplateField> fields,
                               Long institutionId, String operator) {
        // 1) 模拟每个字段是否「已填报」
        Map<Long, Boolean> filledMap = new HashMap<>();
        for (SuperviseTemplateField f : fields) {
            filledMap.put(f.getId(), mockFlag("filled", template.getId(), institutionId, f.getFieldName(), 70));
        }

        // 2) 必填率：必填字段中被填报的比例
        List<SuperviseTemplateField> requiredFields = fields.stream()
                .filter(f -> Integer.valueOf(1).equals(f.getRequired())).toList();
        int requiredFilled = 0;
        List<String> missingFields = new ArrayList<>();
        for (SuperviseTemplateField f : requiredFields) {
            if (Boolean.TRUE.equals(filledMap.get(f.getId()))) {
                requiredFilled++;
            } else {
                missingFields.add(f.getFieldName());
            }
        }
        int requiredRate = requiredFields.isEmpty()
                ? 100 : (int) Math.round(requiredFilled * 100.0 / requiredFields.size());

        // 3) 格式率：已填报且配置了格式规则的字段中，格式合规的比例
        List<SuperviseTemplateField> formatFields = fields.stream()
                .filter(f -> Boolean.TRUE.equals(filledMap.get(f.getId())))
                .filter(f -> StringUtils.hasText(f.getFormatRule()))
                .toList();
        int formatOk = 0;
        List<String> formatErrorFields = new ArrayList<>();
        for (SuperviseTemplateField f : formatFields) {
            if (mockFlag("format", template.getId(), institutionId, f.getFieldName(), 85)) {
                formatOk++;
            } else {
                formatErrorFields.add(f.getFieldName());
            }
        }
        int formatRate = formatFields.isEmpty()
                ? 100 : (int) Math.round(formatOk * 100.0 / formatFields.size());

        // 4) 得分与状态
        int score = (int) Math.round(requiredRate * 0.5 + formatRate * 0.5);
        int status = score >= 60 ? 1 : 0;

        // 5) 备注
        StringBuilder remark = new StringBuilder();
        if (!missingFields.isEmpty()) {
            remark.append("缺失字段：").append(String.join("、", missingFields)).append("；");
        }
        if (!formatErrorFields.isEmpty()) {
            remark.append("格式错误：").append(String.join("、", formatErrorFields)).append("；");
        }
        if (remark.length() == 0) {
            remark.append("全部合规");
        }

        CheckRule r = new CheckRule();
        r.setTemplateId(template.getId());
        r.setInstitutionId(institutionId);
        r.setRequiredRate(requiredRate);
        r.setFormatRate(formatRate);
        r.setScore(score);
        r.setStatus(status);
        r.setRemark(remark.toString());
        r.setOperator(operator);
        r.setCheckTime(LocalDateTime.now());
        r.setCreateTime(LocalDateTime.now());
        r.setUpdateTime(LocalDateTime.now());
        return r;
    }

    /** 确定性伪随机：相同入参结果一致 */
    private boolean mockFlag(String type, Long templateId, Long institutionId, String fieldName, int passPercent) {
        int h = (type + "|" + templateId + "|" + institutionId + "|" + fieldName).hashCode();
        return Math.floorMod(h, 100) < passPercent;
    }

    private CheckRuleVO toVO(CheckRule r, String templateName) {
        CheckRuleVO vo = new CheckRuleVO();
        vo.setId(r.getId());
        vo.setTemplateId(r.getTemplateId());
        vo.setTemplateName(templateName);
        vo.setInstitutionId(r.getInstitutionId());
        vo.setRequiredRate(r.getRequiredRate());
        vo.setFormatRate(r.getFormatRate());
        vo.setScore(r.getScore());
        vo.setStatus(r.getStatus());
        vo.setRemark(r.getRemark());
        vo.setOperator(r.getOperator());
        vo.setCheckTime(r.getCheckTime());
        return vo;
    }
}
