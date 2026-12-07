-- =====================================================
-- 模板定义模块 - 建表脚本（信息披露模板 + 动态字段）
-- 说明：原「supervise_template」废弃，采用 sys_template + sys_template_field 两表级联
-- =====================================================
USE info_disclosure;

-- 模板主表
DROP TABLE IF EXISTS sys_template_field;
DROP TABLE IF EXISTS sys_template;
CREATE TABLE sys_template (
    id            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '模板ID',
    code          VARCHAR(64)  NOT NULL COMMENT '模板编码(唯一，后端自动生成 TPL+时间戳)',
    name          VARCHAR(128) NOT NULL COMMENT '模板名称',
    output_scope  VARCHAR(64)  NOT NULL COMMENT '产出范围',
    deadline      DATE         NULL COMMENT '截止时间(日期)',
    status        TINYINT      NOT NULL DEFAULT 1 COMMENT '状态 1启用 0停用',
    create_time   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_code (code),
    KEY idx_status (status)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '信息披露模板主表';

-- 模板动态字段配置表
CREATE TABLE sys_template_field (
    id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '字段ID',
    template_id BIGINT       NOT NULL COMMENT '所属模板ID(关联sys_template.id)',
    field_name  VARCHAR(64)  NOT NULL COMMENT '字段名',
    required    TINYINT      NOT NULL DEFAULT 0 COMMENT '是否必填 1必填 0选填',
    field_type  VARCHAR(32)  NOT NULL COMMENT '字段类型 TEXT/NUMBER/DATE/PERCENT/PHONE/EMAIL/URL/ENUM/REGEX 等',
    format_rule VARCHAR(255) NULL COMMENT '格式规则(正则/格式约束，可为空)',
    sort        INT          NOT NULL DEFAULT 1 COMMENT '排序号',
    PRIMARY KEY (id),
    KEY idx_template (template_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '信息披露模板动态字段配置表';

-- 示例数据
INSERT INTO sys_template (code, name, output_scope, deadline, status) VALUES
    ('TPL20260101000001', '月度经营数据披露模板', '月度披露报告', '2026-12-31', 1),
    ('TPL20260101000002', '年度审计报告披露模板', '年度披露报告', '2026-12-31', 1);

INSERT INTO sys_template_field (template_id, field_name, required, field_type, format_rule, sort) VALUES
    (1, 'paid_capital',   1, 'NUMBER',  '^\\d+(\\.\\d{1,2})?$',             1),
    (1, 'expected_yield', 1, 'PERCENT', '^(0|[1-9]\\d?)(\\.\\d{1,2})?%?$',  2),
    (1, 'disclose_date',  1, 'DATE',    'yyyy-MM-dd',                       3),
    (1, 'contact_phone',  0, 'PHONE',   '^1\\d{10}$',                       4),
    (2, 'audit_report_no', 1, 'TEXT',   NULL,                               1),
    (2, 'audit_date',      1, 'DATE',   'yyyy-MM-dd',                       2);
