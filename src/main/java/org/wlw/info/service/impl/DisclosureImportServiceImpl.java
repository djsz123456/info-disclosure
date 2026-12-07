package org.wlw.info.service.impl;

import com.alibaba.excel.EasyExcel;
import com.alibaba.excel.ExcelWriter;
import com.alibaba.excel.context.AnalysisContext;
import com.alibaba.excel.read.listener.ReadListener;
import com.alibaba.excel.write.metadata.WriteSheet;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import jakarta.servlet.http.HttpServletResponse;
import org.wlw.info.common.BusinessException;
import org.wlw.info.common.LoginUser;
import org.wlw.info.common.UserContext;
import org.wlw.info.dto.ImportBatchDetailVO;
import org.wlw.info.dto.ImportBatchVO;
import org.wlw.info.dto.ImportConfirmRequest;
import org.wlw.info.dto.ImportConfirmResultVO;
import org.wlw.info.dto.ImportDetailVO;
import org.wlw.info.dto.ImportParseResultVO;
import org.wlw.info.dto.ImportRowVO;
import org.wlw.info.dto.PageResult;
import org.wlw.info.dto.SuperviseTemplateFieldVO;
import org.wlw.info.entity.DisclosureData;
import org.wlw.info.entity.DisclosureImportBatch;
import org.wlw.info.entity.DisclosureImportDetail;
import org.wlw.info.entity.SuperviseTemplate;
import org.wlw.info.entity.SuperviseTemplateField;
import org.wlw.info.entity.SysInstitution;
import org.wlw.info.mapper.DisclosureDataMapper;
import org.wlw.info.mapper.DisclosureImportBatchMapper;
import org.wlw.info.mapper.DisclosureImportDetailMapper;
import org.wlw.info.mapper.InstitutionMapper;
import org.wlw.info.mapper.SuperviseTemplateFieldMapper;
import org.wlw.info.mapper.SuperviseTemplateMapper;
import org.wlw.info.service.DisclosureImportService;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.regex.PatternSyntaxException;
import java.util.stream.Collectors;

/**
 * 信息披露批量导入服务实现（核心）
 *
 * <p>校验逻辑：按 template_id 查询「模板定义」动态字段（必填/格式规则），
 * 每行校验 机构ID存在 → 机构权限 → 必填非空 → 格式规则匹配。</p>
 */
@Service
@RequiredArgsConstructor
public class DisclosureImportServiceImpl implements DisclosureImportService {

    private final SuperviseTemplateMapper templateMapper;
    private final SuperviseTemplateFieldMapper fieldMapper;
    private final InstitutionMapper institutionMapper;
    private final DisclosureImportBatchMapper batchMapper;
    private final DisclosureImportDetailMapper detailMapper;
    private final DisclosureDataMapper dataMapper;
    private final ImportPreviewStore previewStore;

    // ==================== 模板下载 ====================

    @Override
    public void downloadTemplate(Long templateId, HttpServletResponse response) {
        currentUser();
        SuperviseTemplate template = requireTemplate(templateId);
        List<SuperviseTemplateField> fields = loadFields(templateId);

        try {
            response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
            response.setCharacterEncoding("utf-8");
            String fileName = URLEncoder.encode(template.getName() + "-导入模板.xlsx", StandardCharsets.UTF_8)
                    .replaceAll("\\+", "%20");
            response.setHeader("Content-Disposition", "attachment;filename*=utf-8''" + fileName);

            OutputStream os = response.getOutputStream();
            ExcelWriter writer = EasyExcel.write(os).build();

            // Sheet1：披露数据（表头 = 机构ID + 动态字段）
            WriteSheet dataSheet = EasyExcel.writerSheet(0, "披露数据").head(dataHead(fields)).build();
            writer.write(dataRows(fields), dataSheet);

            // Sheet2：填写说明（字段名/必填/类型/格式规则/示例）
            WriteSheet readmeSheet = EasyExcel.writerSheet(1, "填写说明").head(readmeHead()).build();
            writer.write(readmeRows(fields), readmeSheet);

            writer.finish();
            os.flush();
        } catch (IOException e) {
            throw new BusinessException(500, "模板导出失败");
        }
    }

    // ==================== 解析预览 ====================

    @Override
    public ImportParseResultVO parse(Long templateId, MultipartFile file) {
        LoginUser user = currentUser();
        if (templateId == null) {
            throw new BusinessException(400, "请选择模板");
        }
        if (file == null || file.isEmpty()) {
            throw new BusinessException(400, "请上传 Excel 文件");
        }
        SuperviseTemplate template = requireTemplate(templateId);
        List<SuperviseTemplateField> fields = loadFields(templateId);

        List<Map<Integer, String>> rawRows = readExcel(file);
        if (rawRows.size() < 2) {
            throw new BusinessException(400, "Excel 内容为空或仅表头，请填写数据后重试");
        }

        // 表头映射：机构ID 列 + 各字段列
        Map<Integer, String> header = rawRows.get(0);
        Integer instCol = null;
        Map<String, Integer> fieldColMap = new LinkedHashMap<>();
        for (Map.Entry<Integer, String> e : header.entrySet()) {
            String h = normalizeHeader(e.getValue());
            if (h.contains("机构") && (h.contains("id") || h.contains("编号"))) {
                instCol = e.getKey();
            }
        }
        for (SuperviseTemplateField f : fields) {
            String target = normalizeHeader(f.getFieldName());
            for (Map.Entry<Integer, String> e : header.entrySet()) {
                if (normalizeHeader(e.getValue()).equals(target)) {
                    fieldColMap.put(f.getFieldName(), e.getKey());
                    break;
                }
            }
        }
        if (instCol == null) {
            throw new BusinessException(400, "Excel 缺少「机构ID」列，请使用系统下载的模板");
        }

        // 逐行校验
        List<ParsedRow> rows = new ArrayList<>();
        for (int i = 1; i < rawRows.size(); i++) {
            Map<Integer, String> row = rawRows.get(i);
            if (isBlankRow(row)) {
                continue;
            }
            rows.add(validateRow(i, row, instCol, fieldColMap, fields, user));
        }
        if (rows.isEmpty()) {
            throw new BusinessException(400, "未解析到任何数据行");
        }

        int successCount = (int) rows.stream().filter(ParsedRow::isValid).count();
        int failCount = rows.size() - successCount;

        // 缓存快照，返回预览令牌
        ParseSnapshot snapshot = new ParseSnapshot();
        snapshot.setTemplateId(template.getId());
        snapshot.setTemplateName(template.getName());
        snapshot.setOperator(user.getUsername());
        snapshot.setRole(user.getRole());
        snapshot.setOperatorInstitutionId(user.getInstitutionId());
        snapshot.setRows(rows);
        snapshot.setCreateTime(LocalDateTime.now());
        String token = previewStore.put(snapshot);

        ImportParseResultVO vo = new ImportParseResultVO();
        vo.setPreviewToken(token);
        vo.setTemplateId(template.getId());
        vo.setTemplateName(template.getName());
        vo.setTotalCount(rows.size());
        vo.setSuccessCount(successCount);
        vo.setFailCount(failCount);
        vo.setSuccessRows(toRowVOs(rows, true));
        vo.setFailRows(toRowVOs(rows, false));
        vo.setFields(fields.stream().map(f -> {
            SuperviseTemplateFieldVO fv = new SuperviseTemplateFieldVO();
            BeanUtils.copyProperties(f, fv);
            return fv;
        }).toList());
        return vo;
    }

    // ==================== 确认导入（事务） ====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ImportConfirmResultVO confirm(ImportConfirmRequest request) {
        LoginUser user = currentUser();
        ParseSnapshot snapshot = previewStore.get(request.getPreviewToken());
        if (snapshot == null) {
            throw new BusinessException(400, "预览已失效，请重新上传解析");
        }
        if (!snapshot.getOperator().equals(user.getUsername())) {
            throw new BusinessException(403, "无权确认他人上传的预览数据");
        }

        List<ParsedRow> successRows = snapshot.getRows().stream().filter(ParsedRow::isValid).toList();
        if (successRows.isEmpty()) {
            throw new BusinessException(400, "没有可导入的成功数据");
        }
        int failCount = (int) snapshot.getRows().stream().filter(r -> !r.isValid()).count();
        LocalDateTime now = LocalDateTime.now();

        // 1. 成功数据入库 disclosure_data（作为合规检查引擎输入源）
        for (ParsedRow row : successRows) {
            DisclosureData data = new DisclosureData();
            data.setTemplateId(snapshot.getTemplateId());
            data.setInstitutionId(row.getInstitutionId());
            data.setFieldData(row.getFieldData());
            data.setDiscloseDate(resolveDiscloseDate(row.getFieldData()));
            data.setCreateTime(now);
            dataMapper.insert(data);
        }

        // 2. 写批次
        DisclosureImportBatch batch = new DisclosureImportBatch();
        batch.setBatchNo(generateBatchNo());
        batch.setTemplateId(snapshot.getTemplateId());
        batch.setInstitutionId(resolveBatchInstitution(successRows));
        batch.setSuccessCount(successRows.size());
        batch.setFailCount(failCount);
        batch.setStatus(failCount == 0 ? 1 : 2);
        batch.setOperator(user.getUsername());
        batch.setCreateTime(now);
        batchMapper.insert(batch);

        // 3. 写明细（成功 + 失败）
        for (ParsedRow row : snapshot.getRows()) {
            DisclosureImportDetail detail = new DisclosureImportDetail();
            detail.setBatchId(batch.getId());
            detail.setRowNum(row.getRowNum());
            detail.setInstitutionId(row.getInstitutionId());
            detail.setFieldData(row.getFieldData());
            detail.setStatus(row.isValid() ? 1 : 2);
            detail.setErrorMsg(row.getErrorMsg());
            detail.setCreateTime(now);
            detailMapper.insert(detail);
        }

        // 消费掉预览令牌
        previewStore.remove(request.getPreviewToken());

        ImportConfirmResultVO vo = new ImportConfirmResultVO();
        vo.setBatchId(batch.getId());
        vo.setBatchNo(batch.getBatchNo());
        vo.setSuccessCount(successRows.size());
        vo.setFailCount(failCount);
        vo.setStatus(batch.getStatus());
        return vo;
    }

    // ==================== 历史 / 明细 ====================

    @Override
    public PageResult<ImportBatchVO> history(int pageNum, int pageSize, Long templateId, Long institutionId,
                                             Integer status, String startTime, String endTime) {
        LoginUser user = currentUser();
        LambdaQueryWrapper<DisclosureImportBatch> wrapper = new LambdaQueryWrapper<>();
        // 机构管理员仅见本机构批次；监管员纵观全局
        if ("INSTITUTION_ADMIN".equals(user.getRole())) {
            if (user.getInstitutionId() == null) {
                return new PageResult<>(Collections.emptyList(), 0L);
            }
            wrapper.eq(DisclosureImportBatch::getInstitutionId, user.getInstitutionId());
        }
        wrapper.eq(templateId != null, DisclosureImportBatch::getTemplateId, templateId);
        wrapper.eq(institutionId != null, DisclosureImportBatch::getInstitutionId, institutionId);
        wrapper.eq(status != null, DisclosureImportBatch::getStatus, status);
        LocalDateTime start = parseTime(startTime, false);
        LocalDateTime end = parseTime(endTime, true);
        wrapper.ge(start != null, DisclosureImportBatch::getCreateTime, start);
        wrapper.le(end != null, DisclosureImportBatch::getCreateTime, end);
        wrapper.orderByDesc(DisclosureImportBatch::getCreateTime).orderByDesc(DisclosureImportBatch::getId);

        Page<DisclosureImportBatch> page = new Page<>(pageNum, pageSize);
        batchMapper.selectPage(page, wrapper);
        List<DisclosureImportBatch> records = page.getRecords();

        Map<Long, String> templateNames = batchNames(
                records.stream().map(DisclosureImportBatch::getTemplateId).toList(),
                templateMapper::selectBatchIds, SuperviseTemplate::getId, SuperviseTemplate::getName);
        Map<Long, String> institutionNames = batchNames(
                records.stream().map(DisclosureImportBatch::getInstitutionId).toList(),
                institutionMapper::selectBatchIds, SysInstitution::getId, SysInstitution::getOrgName);

        List<ImportBatchVO> list = records.stream().map(b -> {
            ImportBatchVO vo = new ImportBatchVO();
            BeanUtils.copyProperties(b, vo);
            vo.setTemplateName(templateNames.get(b.getTemplateId()));
            vo.setInstitutionName(b.getInstitutionId() == null
                    ? "跨机构批次"
                    : institutionNames.getOrDefault(b.getInstitutionId(), "-"));
            return vo;
        }).toList();
        return new PageResult<>(list, page.getTotal());
    }

    @Override
    public ImportBatchDetailVO details(Long id) {
        LoginUser user = currentUser();
        DisclosureImportBatch batch = batchMapper.selectById(id);
        if (batch == null) {
            throw new BusinessException(400, "批次不存在");
        }
        // 机构管理员仅能查看本机构批次
        if ("INSTITUTION_ADMIN".equals(user.getRole())
                && !Objects.equals(batch.getInstitutionId(), user.getInstitutionId())) {
            throw new BusinessException(403, "无权查看其他机构的导入批次");
        }

        List<DisclosureImportDetail> details = detailMapper.selectList(
                new LambdaQueryWrapper<DisclosureImportDetail>()
                        .eq(DisclosureImportDetail::getBatchId, id)
                        .orderByAsc(DisclosureImportDetail::getRowNum));

        Map<Long, String> institutionNames = batchNames(
                details.stream().map(DisclosureImportDetail::getInstitutionId).toList(),
                institutionMapper::selectBatchIds, SysInstitution::getId, SysInstitution::getOrgName);

        ImportBatchDetailVO vo = new ImportBatchDetailVO();
        vo.setBatchId(batch.getId());
        vo.setBatchNo(batch.getBatchNo());
        vo.setTemplateName(resolveTemplateName(batch.getTemplateId()));
        vo.setInstitutionName(batch.getInstitutionId() == null
                ? "跨机构批次"
                : institutionNames.getOrDefault(batch.getInstitutionId(), "-"));
        vo.setSuccessCount(batch.getSuccessCount());
        vo.setFailCount(batch.getFailCount());
        vo.setStatus(batch.getStatus());
        vo.setDetails(details.stream().map(d -> {
            ImportDetailVO dv = new ImportDetailVO();
            BeanUtils.copyProperties(d, dv);
            dv.setInstitutionName(d.getInstitutionId() == null ? "-"
                    : institutionNames.getOrDefault(d.getInstitutionId(), "-"));
            return dv;
        }).toList());
        return vo;
    }

    // ==================== 错误报告导出 ====================

    @Override
    public void exportErrorReport(Long batchId, HttpServletResponse response) {
        currentUser();
        DisclosureImportBatch batch = batchMapper.selectById(batchId);
        if (batch == null) {
            throw new BusinessException(400, "批次不存在");
        }
        List<DisclosureImportDetail> fails = detailMapper.selectList(
                new LambdaQueryWrapper<DisclosureImportDetail>()
                        .eq(DisclosureImportDetail::getBatchId, batchId)
                        .eq(DisclosureImportDetail::getStatus, 2)
                        .orderByAsc(DisclosureImportDetail::getRowNum));

        Map<Long, String> institutionNames = batchNames(
                fails.stream().map(DisclosureImportDetail::getInstitutionId).toList(),
                institutionMapper::selectBatchIds, SysInstitution::getId, SysInstitution::getOrgName);

        List<List<Object>> data = fails.stream().map(d -> {
            List<Object> row = new ArrayList<>();
            row.add(d.getRowNum());
            row.add(d.getInstitutionId());
            row.add(institutionNames.getOrDefault(d.getInstitutionId(), "-"));
            row.add(d.getErrorMsg());
            return row;
        }).collect(Collectors.toList());
        if (data.isEmpty()) {
            data.add(row("-", "-", "-", "本批次无失败记录"));
        }
        writeErrorReport(response, "导入错误报告-" + batch.getBatchNo(), data);
    }

    @Override
    public void exportPreviewErrorReport(String previewToken, HttpServletResponse response) {
        currentUser();
        ParseSnapshot snapshot = previewStore.get(previewToken);
        if (snapshot == null) {
            throw new BusinessException(400, "预览已失效，请重新上传解析");
        }
        List<ParsedRow> fails = snapshot.getRows().stream().filter(r -> !r.isValid()).toList();
        List<List<Object>> data = fails.stream().map(r -> {
            List<Object> row = new ArrayList<>();
            row.add(r.getRowNum());
            row.add(r.getInstitutionId());
            row.add(r.getInstitutionName());
            row.add(r.getErrorMsg());
            return row;
        }).collect(Collectors.toList());
        if (data.isEmpty()) {
            data.add(row("-", "-", "-", "当前预览无失败记录"));
        }
        writeErrorReport(response, "导入错误报告-预览", data);
    }

    // ==================== 私有工具 ====================

    /** 逐行校验：机构ID存在 → 机构权限 → 必填非空 → 格式规则匹配 */
    private ParsedRow validateRow(int rowNum, Map<Integer, String> row, Integer instCol,
                                  Map<String, Integer> fieldColMap, List<SuperviseTemplateField> fields,
                                  LoginUser user) {
        ParsedRow parsed = new ParsedRow();
        parsed.setRowNum(rowNum);

        // 收集该行字段值
        Map<String, Object> fieldData = new LinkedHashMap<>();
        for (SuperviseTemplateField f : fields) {
            Integer col = fieldColMap.get(f.getFieldName());
            fieldData.put(f.getFieldName(), col == null ? "" : trim(row.get(col)));
        }
        parsed.setFieldData(fieldData);

        // 1. 机构ID 存在
        String instVal = trim(row.get(instCol));
        if (instVal.isEmpty()) {
            parsed.setValid(false);
            parsed.setErrorMsg("机构ID为空");
            return parsed;
        }
        Long institutionId;
        try {
            institutionId = Long.valueOf(instVal);
        } catch (NumberFormatException e) {
            parsed.setValid(false);
            parsed.setErrorMsg("机构ID格式错误：" + instVal);
            return parsed;
        }
        SysInstitution institution = institutionMapper.selectById(institutionId);
        if (institution == null) {
            parsed.setValid(false);
            parsed.setErrorMsg("机构ID不存在：" + institutionId);
            return parsed;
        }
        parsed.setInstitutionId(institutionId);
        parsed.setInstitutionName(institution.getOrgName());

        // 2. 机构权限：机构管理员仅本机构，监管员纵观全局
        if ("INSTITUTION_ADMIN".equals(user.getRole())
                && !Objects.equals(user.getInstitutionId(), institutionId)) {
            parsed.setValid(false);
            parsed.setErrorMsg("无权限：机构管理员仅可导入本机构数据（本机构ID=" + user.getInstitutionId() + "）");
            return parsed;
        }

        // 3. 必填非空 + 4. 格式规则匹配（收集全部错误）
        List<String> errors = new ArrayList<>();
        for (SuperviseTemplateField f : fields) {
            String val = (String) fieldData.get(f.getFieldName());
            if (Integer.valueOf(1).equals(f.getRequired()) && val.isBlank()) {
                errors.add("必填字段[" + f.getFieldName() + "]为空");
                continue;
            }
            if (val.isBlank() || f.getFormatRule() == null || f.getFormatRule().isBlank()) {
                continue;
            }
            String type = f.getFieldType();
            if ("DATE".equalsIgnoreCase(type)) {
                if (!isValidDate(val, f.getFormatRule())) {
                    errors.add("字段[" + f.getFieldName() + "]日期格式不符合[" + f.getFormatRule() + "]：" + val);
                }
            } else if ("DATETIME".equalsIgnoreCase(type)) {
                if (!isValidDateTime(val, f.getFormatRule())) {
                    errors.add("字段[" + f.getFieldName() + "]日期时间格式不符合[" + f.getFormatRule() + "]：" + val);
                }
            } else {
                try {
                    if (!val.trim().matches(f.getFormatRule())) {
                        errors.add("字段[" + f.getFieldName() + "]格式不符合规则[" + f.getFormatRule() + "]：" + val);
                    }
                } catch (PatternSyntaxException ignored) {
                    // 模板配置的正则非法：跳过该字段格式校验，不阻断导入
                }
            }
        }
        if (!errors.isEmpty()) {
            parsed.setValid(false);
            parsed.setErrorMsg(String.join("；", errors));
            return parsed;
        }

        parsed.setValid(true);
        return parsed;
    }

    private List<ImportRowVO> toRowVOs(List<ParsedRow> rows, boolean valid) {
        return rows.stream().filter(r -> r.isValid() == valid).map(r -> {
            ImportRowVO vo = new ImportRowVO();
            vo.setRowNum(r.getRowNum());
            vo.setInstitutionId(r.getInstitutionId());
            vo.setInstitutionName(r.getInstitutionName());
            vo.setFieldData(r.getFieldData());
            vo.setStatus(r.isValid() ? 1 : 2);
            vo.setErrorMsg(r.getErrorMsg());
            return vo;
        }).toList();
    }

    private SuperviseTemplate requireTemplate(Long templateId) {
        SuperviseTemplate t = templateMapper.selectById(templateId);
        if (t == null) {
            throw new BusinessException(400, "模板不存在");
        }
        return t;
    }

    private List<SuperviseTemplateField> loadFields(Long templateId) {
        List<SuperviseTemplateField> fields = fieldMapper.selectList(
                new LambdaQueryWrapper<SuperviseTemplateField>()
                        .eq(SuperviseTemplateField::getTemplateId, templateId)
                        .orderByAsc(SuperviseTemplateField::getSort)
                        .orderByAsc(SuperviseTemplateField::getId));
        if (fields.isEmpty()) {
            throw new BusinessException(400, "该模板未配置字段，请先在「模板定义」中配置");
        }
        return fields;
    }

    private List<Map<Integer, String>> readExcel(MultipartFile file) {
        List<Map<Integer, String>> rows = new ArrayList<>();
        try (InputStream is = file.getInputStream()) {
            EasyExcel.read(is, new ReadListener<Map<Integer, String>>() {
                @Override
                public void invoke(Map<Integer, String> data, AnalysisContext context) {
                    if (data != null && !data.isEmpty()) {
                        rows.add(data);
                    }
                }

                @Override
                public void doAfterAllAnalysed(AnalysisContext context) {
                    // no-op
                }
            }).sheet().headRowNumber(0).doRead();
        } catch (IOException e) {
            throw new BusinessException(400, "Excel 读取失败：" + e.getMessage());
        }
        return rows;
    }

    private boolean isBlankRow(Map<Integer, String> row) {
        if (row == null) {
            return true;
        }
        return row.values().stream().allMatch(v -> v == null || v.isBlank());
    }

    private String trim(String s) {
        return s == null ? "" : s.trim();
    }

    private String normalizeHeader(String s) {
        if (s == null) {
            return "";
        }
        return s.trim().toLowerCase()
                .replace("（必填）", "")
                .replace("(必填)", "")
                .replaceAll("\\*", "")
                .replaceAll("\\s", "");
    }

    private boolean isValidDate(String value, String pattern) {
        String v = value == null ? "" : value.trim();
        if (v.isEmpty()) {
            return false;
        }
        if (v.matches("\\d+(\\.\\d+)?")) {
            return true; // Excel 日期序列号，视为合法
        }
        String p = (pattern == null || pattern.isBlank()) ? "yyyy-MM-dd" : pattern.trim();
        try {
            LocalDate.parse(v, DateTimeFormatter.ofPattern(p));
            return true;
        } catch (Exception ignored) {
            // fallthrough
        }
        try {
            LocalDate.parse(v);
            return true;
        } catch (Exception ignored) {
            // fallthrough
        }
        // 兼容 Excel 日期单元格读取为 "yyyy-MM-dd HH:mm:ss" 的情况
        try {
            if (v.length() >= 10) {
                LocalDate.parse(v.substring(0, 10));
                return true;
            }
        } catch (Exception ignored) {
            // fallthrough
        }
        return false;
    }

    private boolean isValidDateTime(String value, String pattern) {
        String v = value == null ? "" : value.trim();
        if (v.isEmpty()) {
            return false;
        }
        if (v.matches("\\d+(\\.\\d+)?")) {
            return true;
        }
        String p = (pattern == null || pattern.isBlank()) ? "yyyy-MM-dd HH:mm:ss" : pattern.trim();
        try {
            LocalDateTime.parse(v, DateTimeFormatter.ofPattern(p));
            return true;
        } catch (Exception ignored) {
            return false;
        }
    }

    private LocalDate resolveDiscloseDate(Map<String, Object> fieldData) {
        if (fieldData != null) {
            Object v = fieldData.get("disclose_date");
            if (v != null && !v.toString().isBlank()) {
                try {
                    return LocalDate.parse(v.toString().trim());
                } catch (Exception ignored) {
                    // fallthrough
                }
            }
        }
        return LocalDate.now();
    }

    private Long resolveBatchInstitution(List<ParsedRow> successRows) {
        Set<Long> ids = successRows.stream().map(ParsedRow::getInstitutionId)
                .filter(Objects::nonNull).collect(Collectors.toSet());
        return ids.size() == 1 ? ids.iterator().next() : null;
    }

    private String generateBatchNo() {
        return "IMP" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"))
                + (int) (Math.random() * 900 + 100);
    }

    private String resolveTemplateName(Long templateId) {
        if (templateId == null) {
            return "-";
        }
        SuperviseTemplate t = templateMapper.selectById(templateId);
        return t == null ? "-" : t.getName();
    }

    /** 批量解析关联名称，避免 N+1（loader 接收去重后的 ID 集合，返回实体列表） */
    private <K> Map<Long, String> batchNames(Collection<Long> ids,
                                             Function<Collection<Long>, List<K>> loader,
                                             Function<K, Long> keyGetter, Function<K, String> nameGetter) {
        Set<Long> distinct = ids.stream().filter(Objects::nonNull).collect(Collectors.toSet());
        if (distinct.isEmpty()) {
            return Collections.emptyMap();
        }
        List<K> entities = loader.apply(distinct);
        Map<Long, String> result = new LinkedHashMap<>();
        for (K e : entities) {
            result.put(keyGetter.apply(e), nameGetter.apply(e));
        }
        return result;
    }

    /** 构建可变 Object 行，兼容 List<List<Object>> 写入 */
    private List<Object> row(Object... values) {
        return new ArrayList<>(java.util.Arrays.asList(values));
    }

    private List<List<String>> dataHead(List<SuperviseTemplateField> fields) {
        List<List<String>> head = new ArrayList<>();
        head.add(Collections.singletonList("机构ID"));
        for (SuperviseTemplateField f : fields) {
            head.add(Collections.singletonList(f.getFieldName()));
        }
        return head;
    }

    private List<List<Object>> dataRows(List<SuperviseTemplateField> fields) {
        List<List<Object>> rows = new ArrayList<>();
        List<Object> example = new ArrayList<>();
        example.add("2"); // 示例机构A
        for (SuperviseTemplateField f : fields) {
            example.add(sampleValue(f));
        }
        rows.add(example);
        return rows;
    }

    private List<List<String>> readmeHead() {
        List<List<String>> head = new ArrayList<>();
        head.add(Collections.singletonList("字段名"));
        head.add(Collections.singletonList("是否必填"));
        head.add(Collections.singletonList("字段类型"));
        head.add(Collections.singletonList("格式规则"));
        head.add(Collections.singletonList("填写示例"));
        return head;
    }

    private List<List<Object>> readmeRows(List<SuperviseTemplateField> fields) {
        List<List<Object>> rows = new ArrayList<>();
        rows.add(row("机构ID", "必填", "NUMBER", "机构在系统中的ID（机构管理员仅限本机构）", "2"));
        for (SuperviseTemplateField f : fields) {
            rows.add(row(f.getFieldName(),
                    Integer.valueOf(1).equals(f.getRequired()) ? "必填" : "选填",
                    f.getFieldType(),
                    f.getFormatRule() == null ? "" : f.getFormatRule(),
                    sampleValue(f)));
        }
        return rows;
    }

    private String sampleValue(SuperviseTemplateField f) {
        String type = f.getFieldType();
        if (type == null) {
            return "示例文本";
        }
        return switch (type.toUpperCase()) {
            case "NUMBER" -> "1000.00";
            case "PERCENT" -> "8.5%";
            case "DATE" -> "2026-01-01";
            case "DATETIME" -> "2026-01-01 12:00:00";
            case "PHONE" -> "13800000000";
            case "EMAIL" -> "example@fintech.com";
            case "URL" -> "https://www.example.com";
            case "BOOLEAN" -> "是";
            default -> "示例文本";
        };
    }

    private void writeErrorReport(HttpServletResponse response, String fileNamePrefix, List<List<Object>> data) {
        try {
            response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
            response.setCharacterEncoding("utf-8");
            String fileName = URLEncoder.encode(fileNamePrefix + ".xlsx", StandardCharsets.UTF_8)
                    .replaceAll("\\+", "%20");
            response.setHeader("Content-Disposition", "attachment;filename*=utf-8''" + fileName);

            List<List<String>> head = new ArrayList<>();
            head.add(Collections.singletonList("行号"));
            head.add(Collections.singletonList("机构ID"));
            head.add(Collections.singletonList("机构名称"));
            head.add(Collections.singletonList("错误原因"));

            OutputStream os = response.getOutputStream();
            ExcelWriter writer = EasyExcel.write(os).build();
            WriteSheet sheet = EasyExcel.writerSheet("错误报告").head(head).build();
            writer.write(data, sheet);
            writer.finish();
            os.flush();
        } catch (IOException e) {
            throw new BusinessException(500, "错误报告导出失败");
        }
    }

    private LocalDateTime parseTime(String s, boolean endOfDay) {
        if (s == null || s.isBlank()) {
            return null;
        }
        String v = s.trim();
        if (v.matches("\\d{4}-\\d{2}-\\d{2}")) {
            v = v + (endOfDay ? " 23:59:59" : " 00:00:00");
        }
        try {
            return LocalDateTime.parse(v, DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        } catch (Exception e) {
            return null;
        }
    }

    private LoginUser currentUser() {
        LoginUser user = UserContext.get();
        if (user == null) {
            throw new BusinessException(401, "未登录或登录已过期");
        }
        return user;
    }
}
