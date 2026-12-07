-- =====================================================
-- 信息披露批量导入模块 - 建表脚本
-- disclosure_import_batch  ：导入批次主表
-- disclosure_import_detail ：导入明细表（成功/失败行 + 错误原因）
-- disclosure_data          ：真实披露数据主表（导入成功入库，供合规检查引擎使用）
-- 说明：模板动态字段联动「模板定义」模块（sys_template / sys_template_field）
-- =====================================================
USE info_disclosure;

-- 1. 导入批次主表
DROP TABLE IF EXISTS disclosure_import_batch;
CREATE TABLE disclosure_import_batch (
    id             BIGINT      NOT NULL AUTO_INCREMENT COMMENT '批次ID',
    batch_no       VARCHAR(64) NOT NULL COMMENT '批次号(IMP+时间戳+随机数，唯一)',
    template_id    BIGINT      NOT NULL COMMENT '模板ID(关联sys_template.id)',
    institution_id BIGINT      NULL COMMENT '机构ID(关联sys_institution.id，监管员跨机构批次为NULL)',
    success_count  INT         NOT NULL DEFAULT 0 COMMENT '成功行数',
    fail_count     INT         NOT NULL DEFAULT 0 COMMENT '失败行数',
    status         TINYINT     NOT NULL DEFAULT 1 COMMENT '状态 1全部成功 2部分成功 3全部失败(预留)',
    operator       VARCHAR(64) NULL COMMENT '操作人账号',
    create_time    DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_batch_no (batch_no),
    KEY idx_template (template_id),
    KEY idx_institution (institution_id),
    KEY idx_status (status),
    KEY idx_create_time (create_time)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '披露数据导入批次主表';

-- 2. 导入明细表（成功 + 失败行，失败行记录错误原因）
DROP TABLE IF EXISTS disclosure_import_detail;
CREATE TABLE disclosure_import_detail (
    id             BIGINT   NOT NULL AUTO_INCREMENT COMMENT '明细ID',
    batch_id       BIGINT   NOT NULL COMMENT '批次ID(关联disclosure_import_batch.id)',
    row_num        INT      NOT NULL COMMENT 'Excel数据行号(从1开始，不含表头)',
    institution_id BIGINT   NULL COMMENT '机构ID(关联sys_institution.id)',
    field_data     JSON     NULL COMMENT '该行字段数据(JSON，key=字段名 value=字段值)',
    status         TINYINT  NOT NULL DEFAULT 1 COMMENT '状态 1成功 2失败',
    error_msg      VARCHAR(1024) NULL COMMENT '错误原因(失败行)',
    create_time    DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (id),
    KEY idx_batch (batch_id),
    KEY idx_institution (institution_id),
    KEY idx_status (status)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '披露数据导入明细表';

-- 3. 真实披露数据主表（导入成功入库，作为合规检查引擎输入源）
DROP TABLE IF EXISTS disclosure_data;
CREATE TABLE disclosure_data (
    id             BIGINT   NOT NULL AUTO_INCREMENT COMMENT '披露数据ID',
    template_id    BIGINT   NOT NULL COMMENT '模板ID(关联sys_template.id)',
    institution_id BIGINT   NOT NULL COMMENT '机构ID(关联sys_institution.id)',
    field_data     JSON     NULL COMMENT '字段数据(JSON，与模板定义字段一一对应)',
    disclose_date  DATE     NULL COMMENT '披露日期(优先取field_data中disclose_date)',
    create_time    DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (id),
    KEY idx_template (template_id),
    KEY idx_institution (institution_id),
    KEY idx_disclose_date (disclose_date)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '真实披露数据主表';

-- 示例批次数据（便于历史表格演示）
INSERT INTO disclosure_import_batch
    (batch_no, template_id, institution_id, success_count, fail_count, status, operator, create_time) VALUES
    ('IMP20261110090000101', 1, 2, 3, 1, 2, 'org_a', '2026-11-10 09:05:00'),
    ('IMP20261110093000752', 2, 2, 2, 0, 1, 'org_a', '2026-11-10 09:35:00');

INSERT INTO disclosure_import_detail
    (batch_id, row_num, institution_id, field_data, status, error_msg, create_time) VALUES
    (1, 1, 2, '{"paid_capital":"1000.00","expected_yield":"8.5%","disclose_date":"2026-01-01","contact_phone":"13800000002"}', 1, NULL, '2026-11-10 09:05:01'),
    (1, 2, 2, '{"paid_capital":"2000.00","expected_yield":"9.0%","disclose_date":"2026-02-01","contact_phone":"13800000003"}', 1, NULL, '2026-11-10 09:05:01'),
    (1, 3, 2, '{"paid_capital":"","expected_yield":"10%","disclose_date":"2026-03-01","contact_phone":"13800000004"}', 2, '必填字段[paid_capital]为空', '2026-11-10 09:05:01'),
    (2, 1, 2, '{"audit_report_no":"AR2026001","audit_date":"2026-01-15"}', 1, NULL, '2026-11-10 09:35:01'),
    (2, 2, 2, '{"audit_report_no":"AR2026002","audit_date":"2026-02-20"}', 1, NULL, '2026-11-10 09:35:01');
