package org.wlw.info.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.wlw.info.common.BusinessException;
import org.wlw.info.dto.PageResult;
import org.wlw.info.dto.SuperviseTemplateFieldVO;
import org.wlw.info.dto.TemplateSnapshotVO;
import org.wlw.info.dto.TemplateVersionVO;
import org.wlw.info.dto.VersionGenerateRequest;
import org.wlw.info.entity.SuperviseTemplate;
import org.wlw.info.entity.SuperviseTemplateField;
import org.wlw.info.entity.TemplateVersion;
import org.wlw.info.mapper.SuperviseTemplateFieldMapper;
import org.wlw.info.mapper.SuperviseTemplateMapper;
import org.wlw.info.mapper.TemplateVersionMapper;
import org.wlw.info.service.TemplateVersionService;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 模板版本业务实现
 *
 * <p>「生成新版本」把当前模板结构（基础信息 + 动态字段）序列化为 JSON 快照，
 * 版本号自增（v1.0.0 → v1.0.1 → ...），供历史回溯与对比。</p>
 */
@Service
@RequiredArgsConstructor
public class TemplateVersionServiceImpl extends ServiceImpl<TemplateVersionMapper, TemplateVersion>
        implements TemplateVersionService {

    private final SuperviseTemplateMapper templateMapper;
    private final SuperviseTemplateFieldMapper fieldMapper;
    private final ObjectMapper objectMapper;

    @Override
    public PageResult<TemplateVersionVO> list(Integer pageNum, Integer pageSize, String templateName, String versionNo) {
        LambdaQueryWrapper<TemplateVersion> wrapper = new LambdaQueryWrapper<>();
        wrapper.like(StringUtils.hasText(versionNo), TemplateVersion::getVersionNo, versionNo);
        if (StringUtils.hasText(templateName)) {
            List<Long> tids = templateMapper.selectList(new LambdaQueryWrapper<SuperviseTemplate>()
                            .like(SuperviseTemplate::getName, templateName))
                    .stream().map(SuperviseTemplate::getId).toList();
            if (tids.isEmpty()) {
                return new PageResult<>(List.of(), 0L);
            }
            wrapper.in(TemplateVersion::getTemplateId, tids);
        }
        wrapper.orderByDesc(TemplateVersion::getCreateTime).orderByDesc(TemplateVersion::getId);

        Page<TemplateVersion> page = page(new Page<>(pageNum, pageSize), wrapper);

        Set<Long> tids = page.getRecords().stream().map(TemplateVersion::getTemplateId).collect(Collectors.toSet());
        Map<Long, String> nameMap = new HashMap<>();
        if (!tids.isEmpty()) {
            templateMapper.selectBatchIds(tids).forEach(t -> nameMap.put(t.getId(), t.getName()));
        }

        List<TemplateVersionVO> list = page.getRecords().stream().map(v -> {
            TemplateVersionVO vo = new TemplateVersionVO();
            vo.setId(v.getId());
            vo.setTemplateId(v.getTemplateId());
            vo.setTemplateName(nameMap.get(v.getTemplateId()));
            vo.setVersionNo(v.getVersionNo());
            vo.setChangeSummary(v.getChangeSummary());
            vo.setCreator(v.getCreator());
            vo.setCreateTime(v.getCreateTime());
            return vo;
        }).toList();
        return new PageResult<>(list, page.getTotal());
    }

    @Override
    public TemplateVersionVO snapshot(Long id) {
        TemplateVersion v = getById(id);
        if (v == null) {
            throw new BusinessException(400, "版本不存在");
        }
        TemplateVersionVO vo = baseVO(v);
        if (StringUtils.hasText(v.getSnapshotJson())) {
            try {
                TemplateSnapshotVO snap = objectMapper.readValue(v.getSnapshotJson(), TemplateSnapshotVO.class);
                vo.setSnapshot(snap);
                vo.setTemplateName(snap.getTemplateName());
            } catch (JsonProcessingException e) {
                throw new BusinessException(500, "快照解析失败");
            }
        }
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public TemplateVersionVO generate(VersionGenerateRequest request, String creator) {
        SuperviseTemplate template = templateMapper.selectById(request.getTemplateId());
        if (template == null) {
            throw new BusinessException(400, "模板不存在");
        }
        List<SuperviseTemplateField> fields = fieldMapper.selectList(
                new LambdaQueryWrapper<SuperviseTemplateField>()
                        .eq(SuperviseTemplateField::getTemplateId, template.getId())
                        .orderByAsc(SuperviseTemplateField::getSort)
                        .orderByAsc(SuperviseTemplateField::getId));

        String versionNo = nextVersion(template.getId());

        // 构建字段配置快照
        TemplateSnapshotVO snap = new TemplateSnapshotVO();
        snap.setTemplateId(template.getId());
        snap.setTemplateName(template.getName());
        snap.setOutputScope(template.getOutputScope());
        snap.setDeadline(template.getDeadline() == null ? null : template.getDeadline().toString());
        snap.setStatus(template.getStatus());
        snap.setFields(fields.stream().map(f -> {
            SuperviseTemplateFieldVO fv = new SuperviseTemplateFieldVO();
            fv.setFieldName(f.getFieldName());
            fv.setRequired(f.getRequired());
            fv.setFieldType(f.getFieldType());
            fv.setFormatRule(f.getFormatRule());
            fv.setSort(f.getSort());
            return fv;
        }).toList());

        String snapshotJson;
        try {
            snapshotJson = objectMapper.writeValueAsString(snap);
        } catch (JsonProcessingException e) {
            throw new BusinessException(500, "快照序列化失败");
        }

        int requiredCount = (int) fields.stream()
                .filter(f -> Integer.valueOf(1).equals(f.getRequired())).count();
        String summary = StringUtils.hasText(request.getChangeSummary())
                ? request.getChangeSummary()
                : "生成快照：字段 " + fields.size() + " 项（必填 " + requiredCount + " 项）";

        TemplateVersion v = new TemplateVersion();
        v.setTemplateId(template.getId());
        v.setVersionNo(versionNo);
        v.setChangeSummary(summary);
        v.setSnapshotJson(snapshotJson);
        v.setCreator(creator);
        v.setCreateTime(LocalDateTime.now());
        save(v);

        TemplateVersionVO vo = baseVO(v);
        vo.setTemplateName(template.getName());
        vo.setSnapshot(snap);
        return vo;
    }

    @Override
    public void delete(Long id) {
        if (getById(id) == null) {
            throw new BusinessException(400, "版本不存在");
        }
        removeById(id);
    }

    /** 版本号自增：取该模板最新版本，patch 段 +1，无历史则 v1.0.0 */
    private String nextVersion(Long templateId) {
        List<TemplateVersion> latest = list(new LambdaQueryWrapper<TemplateVersion>()
                .eq(TemplateVersion::getTemplateId, templateId)
                .orderByDesc(TemplateVersion::getId)
                .last("limit 1"));
        if (latest.isEmpty()) {
            return "v1.0.0";
        }
        String v = latest.get(0).getVersionNo();
        try {
            String[] parts = v.replaceFirst("^v", "").split("\\.");
            int major = Integer.parseInt(parts[0]);
            int minor = Integer.parseInt(parts[1]);
            int patch = Integer.parseInt(parts[2]);
            patch++;
            return "v" + major + "." + minor + "." + patch;
        } catch (Exception e) {
            return "v1.0.0";
        }
    }

    private TemplateVersionVO baseVO(TemplateVersion v) {
        TemplateVersionVO vo = new TemplateVersionVO();
        vo.setId(v.getId());
        vo.setTemplateId(v.getTemplateId());
        vo.setVersionNo(v.getVersionNo());
        vo.setChangeSummary(v.getChangeSummary());
        vo.setCreator(v.getCreator());
        vo.setCreateTime(v.getCreateTime());
        return vo;
    }
}
