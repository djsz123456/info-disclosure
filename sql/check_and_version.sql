-- =====================================================
-- 规则配置 + 版本管理 - 建表脚本
-- check_rule：合规检查结果（执行检查后保存）
-- template_version：模板版本快照（生成新版本时复制模板结构）
-- =====================================================
USE info_disclosure;

-- 合规检查结果表
DROP TABLE IF EXISTS check_rule;
CREATE TABLE check_rule (
    id             BIGINT       NOT NULL AUTO_INCREMENT COMMENT '检查记录ID',
    template_id    BIGINT       NOT NULL COMMENT '关联模板ID(sys_template.id)',
    institution_id BIGINT       NOT NULL COMMENT '被检查机构ID(sys_institution.id)',
    required_rate  INT          NOT NULL DEFAULT 0 COMMENT '必填完成率(0-100)',
    format_rate    INT          NOT NULL DEFAULT 0 COMMENT '格式合规率(0-100)',
    score          INT          NOT NULL DEFAULT 0 COMMENT '检查得分(0-100，必填50%+格式50%)',
    status         TINYINT      NOT NULL DEFAULT 0 COMMENT '状态 1通过 0不通过 2待检(预留)',
    remark         VARCHAR(512) NULL COMMENT '备注(缺失字段/格式错误)',
    operator       VARCHAR(64)  NULL COMMENT '操作人账号',
    check_time     DATETIME     NULL COMMENT '检查时间',
    create_time    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    KEY idx_template (template_id),
    KEY idx_institution (institution_id),
    KEY idx_status (status)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '合规检查结果表';

-- 模板版本快照表
DROP TABLE IF EXISTS template_version;
CREATE TABLE template_version (
    id             BIGINT       NOT NULL AUTO_INCREMENT COMMENT '版本ID',
    template_id    BIGINT       NOT NULL COMMENT '关联模板ID(sys_template.id)',
    version_no     VARCHAR(32)  NOT NULL COMMENT '版本号，如 v1.0.0',
    change_summary VARCHAR(255) NULL COMMENT '变更摘要',
    snapshot_json  TEXT         NULL COMMENT '字段配置快照(JSON)',
    creator        VARCHAR(64)  NULL COMMENT '变更人账号',
    create_time    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (id),
    KEY idx_template (template_id),
    KEY idx_version_no (version_no)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '模板版本快照表';
