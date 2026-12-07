package org.wlw.info.util;

import com.alibaba.excel.EasyExcel;
import com.alibaba.excel.ExcelWriter;
import com.alibaba.excel.write.metadata.WriteSheet;
import jakarta.servlet.http.HttpServletResponse;
import org.wlw.info.dto.ReportPreviewVO;
import org.wlw.info.dto.ReportResultVO;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * 合规报告导出工具类（EasyExcel，课设简化仅导出 Excel）
 */
public final class ReportExportUtil {

    private static final DateTimeFormatter DTF = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private ReportExportUtil() {
    }

    /**
     * 导出汇总（监管员）：批次下所有机构结果
     */
    public static void writeSummary(HttpServletResponse response, String fileName, List<ReportResultVO> rows) throws IOException {
        prepare(response, fileName);
        List<List<String>> head = List.of(
                List.of("批次号"), List.of("机构名称"), List.of("模板名称"), List.of("检查时间"),
                List.of("合规分"), List.of("合规状态"), List.of("问题数"));
        List<List<Object>> data = rows.stream()
                .map(r -> List.<Object>of(
                        r.getBatchNo(), r.getOrgName(), r.getTemplateName(), fmt(r.getCheckTime()),
                        r.getScore(), levelLabel(r.getStatus()), r.getIssueCount()))
                .toList();

        ExcelWriter writer = EasyExcel.write(response.getOutputStream()).build();
        WriteSheet sheet = EasyExcel.writerSheet("合规结果汇总").head(head).build();
        writer.write(data, sheet);
        writer.finish();
    }

    /**
     * 导出单机构报告：报告信息 + 问题清单（含整改建议）
     */
    public static void writeDetail(HttpServletResponse response, String fileName, ReportPreviewVO p) throws IOException {
        prepare(response, fileName);

        List<List<String>> infoHead = List.of(List.of("项目"), List.of("内容"));
        List<List<Object>> infoData = List.of(
                List.of("批次号", p.getBatchNo()),
                List.of("机构名称", p.getOrgName()),
                List.of("统一社会信用代码", p.getCreditCode()),
                List.of("模板名称", p.getTemplateName()),
                List.of("检查时间", fmt(p.getCheckTime())),
                List.of("合规分", p.getScore()),
                List.of("合规状态", levelLabel(p.getStatus())),
                List.of("问题数", p.getIssueCount()));

        List<List<String>> issueHead = List.of(
                List.of("规则名"), List.of("字段"), List.of("规则描述"), List.of("实际值"),
                List.of("预期值"), List.of("扣分"), List.of("整改建议"));
        List<List<Object>> issueData = p.getIssues() == null ? List.of() : p.getIssues().stream()
                .map(i -> List.<Object>of(
                        i.getRuleName(), i.getFieldName(), i.getRuleDesc(), i.getActualValue(),
                        i.getExpectedValue(), i.getDeductScore(), i.getSuggestion()))
                .toList();

        ExcelWriter writer = EasyExcel.write(response.getOutputStream()).build();
        writer.write(infoData, EasyExcel.writerSheet("报告信息").head(infoHead).build());
        writer.write(issueData, EasyExcel.writerSheet("问题清单").head(issueHead).build());
        writer.finish();
    }

    private static void prepare(HttpServletResponse response, String fileName) {
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setCharacterEncoding("utf-8");
        String encoded = URLEncoder.encode(fileName, StandardCharsets.UTF_8).replace("+", "%20");
        response.setHeader("Content-Disposition", "attachment;filename=" + encoded);
    }

    private static String levelLabel(Integer status) {
        return switch (status == null ? 0 : status) {
            case 1 -> "合格";
            case 2 -> "预警";
            case 3 -> "不合格";
            default -> "未知";
        };
    }

    private static String fmt(LocalDateTime t) {
        return t == null ? "" : t.format(DTF);
    }
}
