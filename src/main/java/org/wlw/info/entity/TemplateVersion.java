package org.wlw.info.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 模板版本表（template_version）
 *
 * <p>每次「生成新版本」把当前模板结构（基础信息 + 动态字段）序列化为 JSON 快照存储，
 * 用于回溯与对比历史配置。</p>
 */
@Data
@TableName("template_version")
public class TemplateVersion {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 关联模板ID（sys_template.id） */
    private Long templateId;

    /** 版本号，如 v1.0.0 */
    private String versionNo;

    /** 变更摘要 */
    private String changeSummary;

    /** 字段配置快照（JSON 文本） */
    private String snapshotJson;

    /** 变更人（生成版本的账号） */
    private String creator;

    /** 创建时间 */
    private LocalDateTime createTime;
}
