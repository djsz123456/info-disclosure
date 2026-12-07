package org.wlw.info.service.impl;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 一次解析的完整快照（内部模型）
 *
 * <p>parse 结束后缓存到内存，confirm 时按 previewToken 取出并事务落库，
 * 实现「解析预览」与「确认入库」解耦。</p>
 */
@Data
class ParseSnapshot {

    private Long templateId;

    private String templateName;

    /** 解析操作人账号（confirm 时校验归属，防止确认他人预览） */
    private String operator;

    /** 解析操作人角色 */
    private String role;

    /** 解析操作人所属机构（机构管理员受限本机构） */
    private Long operatorInstitutionId;

    /** 全部行（成功 + 失败） */
    private List<ParsedRow> rows;

    private LocalDateTime createTime;
}
