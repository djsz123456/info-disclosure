package org.wlw.info.dto;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 模板版本出参（列表/快照共用；快照接口才带 snapshot 明细）
 */
@Data
public class TemplateVersionVO {

    private Long id;

    private Long templateId;

    private String templateName;

    private String versionNo;

    private String changeSummary;

    private String creator;

    private LocalDateTime createTime;

    /** 快照明细（snapshot 接口返回，列表为 null） */
    private TemplateSnapshotVO snapshot;
}
