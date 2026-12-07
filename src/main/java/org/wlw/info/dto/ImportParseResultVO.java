package org.wlw.info.dto;

import lombok.Data;

import java.util.List;

/**
 * 上传解析结果（预览）
 *
 * <p>parse 接口返回：成功/失败行列表 + 错误原因，附带 previewToken 供 confirm 幂等引用。</p>
 */
@Data
public class ImportParseResultVO {

    /** 预览令牌（confirm / 预览错误报告 时回传） */
    private String previewToken;

    private Long templateId;

    private String templateName;

    /** 数据总行数 */
    private Integer totalCount;

    /** 成功行数 */
    private Integer successCount;

    /** 失败行数 */
    private Integer failCount;

    /** 成功行列表 */
    private List<ImportRowVO> successRows;

    /** 失败行列表 */
    private List<ImportRowVO> failRows;

    /** 模板字段定义（联动模板定义模块，供前端动态渲染列与结构说明） */
    private List<SuperviseTemplateFieldVO> fields;
}
