package org.wlw.info.dto;

import lombok.Data;

import java.util.List;

/**
 * 模板快照结构化对象（snapshot_json 解析结果）
 */
@Data
public class TemplateSnapshotVO {

    private Long templateId;

    private String templateName;

    private String outputScope;

    /** 截止时间（快照内以字符串存储，避免序列化差异） */
    private String deadline;

    private Integer status;

    /** 字段配置快照 */
    private List<SuperviseTemplateFieldVO> fields;
}
