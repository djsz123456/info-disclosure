package org.wlw.info.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.wlw.info.common.BusinessException;
import org.wlw.info.dto.PageResult;
import org.wlw.info.dto.SuperviseTemplateDTO;
import org.wlw.info.dto.SuperviseTemplateFieldDTO;
import org.wlw.info.dto.SuperviseTemplateFieldVO;
import org.wlw.info.dto.SuperviseTemplateVO;
import org.wlw.info.entity.SuperviseTemplate;
import org.wlw.info.entity.SuperviseTemplateField;
import org.wlw.info.mapper.SuperviseTemplateFieldMapper;
import org.wlw.info.mapper.SuperviseTemplateMapper;
import org.wlw.info.service.SuperviseTemplateService;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

@Service
@RequiredArgsConstructor
public class SuperviseTemplateServiceImpl extends ServiceImpl<SuperviseTemplateMapper, SuperviseTemplate>
        implements SuperviseTemplateService {

    private final SuperviseTemplateFieldMapper fieldMapper;

    @Override
    public PageResult<SuperviseTemplateVO> list(Integer pageNum, Integer pageSize, String name, Integer status, String outputScope) {
        LambdaQueryWrapper<SuperviseTemplate> wrapper = new LambdaQueryWrapper<>();
        wrapper.like(StringUtils.hasText(name), SuperviseTemplate::getName, name);
        wrapper.eq(status != null, SuperviseTemplate::getStatus, status);
        wrapper.like(StringUtils.hasText(outputScope), SuperviseTemplate::getOutputScope, outputScope);
        wrapper.orderByDesc(SuperviseTemplate::getCreateTime).orderByDesc(SuperviseTemplate::getId);

        Page<SuperviseTemplate> page = page(new Page<>(pageNum, pageSize), wrapper);

        // 批量统计每个模板的必填字段数，避免 N+1
        List<Long> ids = page.getRecords().stream().map(SuperviseTemplate::getId).toList();
        Map<Long, Integer> requiredCountMap = new HashMap<>();
        if (!ids.isEmpty()) {
            fieldMapper.selectList(new LambdaQueryWrapper<SuperviseTemplateField>()
                            .in(SuperviseTemplateField::getTemplateId, ids)
                            .eq(SuperviseTemplateField::getRequired, 1))
                    .forEach(f -> requiredCountMap.merge(f.getTemplateId(), 1, Integer::sum));
        }

        List<SuperviseTemplateVO> list = page.getRecords().stream().map(t -> {
            SuperviseTemplateVO vo = new SuperviseTemplateVO();
            BeanUtils.copyProperties(t, vo);
            vo.setRequiredFieldCount(requiredCountMap.getOrDefault(t.getId(), 0));
            return vo;
        }).toList();

        return new PageResult<>(list, page.getTotal());
    }

    @Override
    public SuperviseTemplateVO detail(Long id) {
        SuperviseTemplate t = getById(id);
        if (t == null) {
            throw new BusinessException(400, "模板不存在");
        }
        SuperviseTemplateVO vo = new SuperviseTemplateVO();
        BeanUtils.copyProperties(t, vo);

        List<SuperviseTemplateField> fields = fieldMapper.selectList(
                new LambdaQueryWrapper<SuperviseTemplateField>()
                        .eq(SuperviseTemplateField::getTemplateId, id)
                        .orderByAsc(SuperviseTemplateField::getSort)
                        .orderByAsc(SuperviseTemplateField::getId));

        vo.setFields(fields.stream().map(f -> {
            SuperviseTemplateFieldVO fv = new SuperviseTemplateFieldVO();
            BeanUtils.copyProperties(f, fv);
            return fv;
        }).toList());
        vo.setRequiredFieldCount((int) fields.stream()
                .filter(f -> Integer.valueOf(1).equals(f.getRequired())).count());
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void add(SuperviseTemplateDTO dto) {
        SuperviseTemplate t = new SuperviseTemplate();
        t.setCode(generateCode());
        t.setName(dto.getName());
        t.setOutputScope(dto.getOutputScope());
        t.setDeadline(dto.getDeadline());
        t.setStatus(dto.getStatus() == null ? 1 : dto.getStatus());
        t.setCreateTime(LocalDateTime.now());
        t.setUpdateTime(LocalDateTime.now());
        save(t);
        saveFields(t.getId(), dto.getFields());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(SuperviseTemplateDTO dto) {
        if (dto.getId() == null) {
            throw new BusinessException(400, "模板ID不能为空");
        }
        SuperviseTemplate t = getById(dto.getId());
        if (t == null) {
            throw new BusinessException(400, "模板不存在");
        }
        // 编码在新增时生成后不再变更，仅更新基础信息
        t.setName(dto.getName());
        t.setOutputScope(dto.getOutputScope());
        t.setDeadline(dto.getDeadline());
        if (dto.getStatus() != null) {
            t.setStatus(dto.getStatus());
        }
        t.setUpdateTime(LocalDateTime.now());
        updateById(t);

        // 字段级联保存：先删后插，保证与模板一致
        fieldMapper.delete(new LambdaQueryWrapper<SuperviseTemplateField>()
                .eq(SuperviseTemplateField::getTemplateId, dto.getId()));
        saveFields(dto.getId(), dto.getFields());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        SuperviseTemplate t = getById(id);
        if (t == null) {
            throw new BusinessException(400, "模板不存在");
        }
        removeById(id);
        fieldMapper.delete(new LambdaQueryWrapper<SuperviseTemplateField>()
                .eq(SuperviseTemplateField::getTemplateId, id));
    }

    @Override
    public void changeStatus(Long id, Integer status) {
        SuperviseTemplate t = getById(id);
        if (t == null) {
            throw new BusinessException(400, "模板不存在");
        }
        t.setStatus(status == null ? 1 : status);
        t.setUpdateTime(LocalDateTime.now());
        updateById(t);
    }

    /** 批量保存字段明细，sort 缺省按传入顺序补齐 */
    private void saveFields(Long templateId, List<SuperviseTemplateFieldDTO> fields) {
        for (int i = 0; i < fields.size(); i++) {
            SuperviseTemplateFieldDTO fd = fields.get(i);
            SuperviseTemplateField f = new SuperviseTemplateField();
            f.setTemplateId(templateId);
            f.setFieldName(fd.getFieldName());
            f.setRequired(fd.getRequired() == null ? 0 : fd.getRequired());
            f.setFieldType(fd.getFieldType());
            f.setFormatRule(fd.getFormatRule());
            f.setSort(fd.getSort() != null ? fd.getSort() : i + 1);
            fieldMapper.insert(f);
        }
    }

    /** 生成唯一模板编码：TPL + 时间戳 + 3 位随机数，冲突则重试 */
    private String generateCode() {
        String code;
        do {
            code = "TPL" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"))
                    + ThreadLocalRandom.current().nextInt(100, 1000);
        } while (getOne(new LambdaQueryWrapper<SuperviseTemplate>()
                .eq(SuperviseTemplate::getCode, code)) != null);
        return code;
    }
}
