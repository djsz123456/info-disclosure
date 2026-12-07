-- =====================================================
-- 合规检查引擎模块 - 建表脚本（仅新增，不修改原有表）
-- 说明：
--   check_batch   ：检查批次（一次「发起检查」= 一个批次）
--   check_result  ：机构合规结果（批次内每个机构一条，唯一 batch_id + org_id）
--   check_issue   ：问题项明细（逐规则命中记录，含扣分/整改建议）
--   check_log     ：执行日志（可选，记录批次执行过程/异常）
-- 关联（仅逻辑外键，不建物理外键约束）：
--   check_batch.template_id    -> sys_template.id
--   check_batch.data_batch_id  -> disclosure_import_batch.id（溯源，空=最新）
--   check_batch.org_id         -> sys_institution.id（范围=本机构时）
--   check_result.batch_id      -> check_batch.id
--   check_result.org_id        -> sys_institution.id
--   check_issue.result_id      -> check_result.id
--   check_issue.rule_id        -> sys_template_field.id（引擎以模板字段派生规则）
-- =====================================================
USE info_disclosure;

-- 1. 检查批次主表
DROP TABLE IF EXISTS check_batch;
CREATE TABLE check_batch (
    id            BIGINT      NOT NULL AUTO_INCREMENT COMMENT '检查批次ID',
    batch_no      VARCHAR(64) NOT NULL COMMENT '批次号(ENG+时间戳+随机数，唯一)',
    template_id   BIGINT      NOT NULL COMMENT '模板ID(关联sys_template.id)',
    data_batch_id BIGINT      NULL COMMENT '披露数据批次ID(关联disclosure_import_batch.id，空=最新)',
    trigger_type  TINYINT     NOT NULL DEFAULT 1 COMMENT '触发方式 1手动 2定时(预留)',
    scope         TINYINT     NOT NULL DEFAULT 1 COMMENT '检查范围 1全量 2本机构',
    org_id        BIGINT      NULL COMMENT '机构ID(范围为本机构时，关联sys_institution.id)',
    total_count   INT         NOT NULL DEFAULT 0 COMMENT '机构总数',
    pass_count    INT         NOT NULL DEFAULT 0 COMMENT '合格机构数',
    warn_count    INT         NOT NULL DEFAULT 0 COMMENT '预警机构数',
    fail_count    INT         NOT NULL DEFAULT 0 COMMENT '不合格机构数',
    status        TINYINT     NOT NULL DEFAULT 0 COMMENT '状态 0进行中 1完成 2失败',
    cost_time     BIGINT      NULL COMMENT '耗时(毫秒)',
    create_by     VARCHAR(64) NULL COMMENT '发起人账号',
    create_time   DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    finish_time   DATETIME    NULL COMMENT '完成时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_batch_no (batch_no),
    KEY idx_template (template_id),
    KEY idx_data_batch (data_batch_id),
    KEY idx_org (org_id),
    KEY idx_status (status),
    KEY idx_create_time (create_time)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '合规检查批次表';

-- 2. 机构合规结果表
DROP TABLE IF EXISTS check_result;
CREATE TABLE check_result (
    id            BIGINT   NOT NULL AUTO_INCREMENT COMMENT '结果ID',
    batch_id      BIGINT   NOT NULL COMMENT '检查批次ID(关联check_batch.id)',
    org_id        BIGINT   NOT NULL COMMENT '机构ID(关联sys_institution.id)',
    template_id   BIGINT   NOT NULL COMMENT '模板ID(关联sys_template.id)',
    score         INT      NOT NULL DEFAULT 100 COMMENT '合规分(0-100)',
    status        TINYINT  NOT NULL DEFAULT 1 COMMENT '结果 1合格 2预警 3不合格',
    issue_count   INT      NOT NULL DEFAULT 0 COMMENT '问题项数',
    data_snapshot TEXT     NULL COMMENT '披露数据快照(JSON，可选)',
    create_time   DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_batch_org (batch_id, org_id),
    KEY idx_org (org_id),
    KEY idx_template (template_id),
    KEY idx_status (status)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '机构合规检查结果表';

-- 3. 问题项明细表
DROP TABLE IF EXISTS check_issue;
CREATE TABLE check_issue (
    id             BIGINT       NOT NULL AUTO_INCREMENT COMMENT '问题项ID',
    result_id      BIGINT       NOT NULL COMMENT '结果ID(关联check_result.id)',
    rule_id        BIGINT       NOT NULL COMMENT '规则ID(关联sys_template_field.id)',
    rule_name      VARCHAR(128) NOT NULL COMMENT '规则名(如 paid_capital必填校验)',
    field_name     VARCHAR(64)  NOT NULL COMMENT '字段名',
    rule_desc      VARCHAR(255) NULL COMMENT '规则描述',
    actual_value   VARCHAR(512) NULL COMMENT '实际值',
    expected_value VARCHAR(255) NULL COMMENT '预期值',
    deduct_score   INT          NOT NULL DEFAULT 0 COMMENT '扣分',
    suggestion     VARCHAR(512) NULL COMMENT '整改建议',
    create_time    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (id),
    KEY idx_result (result_id),
    KEY idx_rule (rule_id),
    KEY idx_rule_name (rule_name)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '合规检查问题项明细表';

-- 4. 执行日志表（可选）
DROP TABLE IF EXISTS check_log;
CREATE TABLE check_log (
    id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '日志ID',
    batch_id    BIGINT       NOT NULL COMMENT '检查批次ID(关联check_batch.id)',
    level       VARCHAR(16)  NOT NULL DEFAULT 'INFO' COMMENT '级别 INFO/WARN/ERROR',
    message     VARCHAR(512) NULL COMMENT '日志内容',
    cost_time   BIGINT       NULL COMMENT '耗时(毫秒)',
    create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '记录时间',
    PRIMARY KEY (id),
    KEY idx_batch (batch_id),
    KEY idx_level (level)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '合规检查执行日志表';

-- =====================================================
-- 示例初始化数据（便于课设演示）
-- 补充第3家真实机构（示例机构C），并补齐披露数据，使「发起检查」可端到端演示
-- =====================================================

-- 机构C（已存在则跳过）
INSERT INTO sys_institution (id, org_name, credit_code, contact_person, phone, address, status) VALUES
    (4, '示例机构C', 'ABCD00000000000004', '100004', '13800000004', '杭州市滨江区', 1)
    ON DUPLICATE KEY UPDATE org_name = org_name;

-- 披露数据（模板1=月度经营数据披露模板），逐机构构造 合格/预警/不合格：
--   机构A(2) 合格：字段齐全且格式正确
--   机构B(3) 预警：disclose_date 缺失 + contact_phone 格式错（扣23 -> 77）
--   机构C(4) 不合格：paid_capital 缺失 + expected_yield 格式错 + disclose_date 缺失（扣38 -> 62）
INSERT INTO disclosure_data (template_id, institution_id, field_data, disclose_date, create_time) VALUES
    (1, 2, '{"paid_capital":"1000.00","expected_yield":"8.5%","disclose_date":"2026-01-01","contact_phone":"13800000002"}', '2026-01-01', '2026-11-10 09:05:01'),
    (1, 3, '{"paid_capital":"2000.00","expected_yield":"9.0%","contact_phone":"1380"}',                      NULL,          '2026-11-10 09:05:02'),
    (1, 4, '{"paid_capital":"","expected_yield":"abc","contact_phone":"13800000004"}',                        NULL,          '2026-11-10 09:05:03');

-- 1个完成批次（1全量，1合格/1预警/1不合格）
INSERT INTO check_batch
    (id, batch_no, template_id, data_batch_id, trigger_type, scope, org_id,
     total_count, pass_count, warn_count, fail_count, status, cost_time, create_by, create_time, finish_time) VALUES
    (1, 'ENG20261120090000101', 1, 1, 1, 1, NULL,
     3, 1, 1, 1, 1, 1523, 'admin', '2026-11-20 09:00:00', '2026-11-20 09:00:02');

-- 3机构结果（合格/预警/不合格）
INSERT INTO check_result (id, batch_id, org_id, template_id, score, status, issue_count, data_snapshot, create_time) VALUES
    (1, 1, 2, 1, 100, 1, 0, '{"paid_capital":"1000.00","expected_yield":"8.5%","disclose_date":"2026-01-01","contact_phone":"13800000002"}', '2026-11-20 09:00:01'),
    (2, 1, 3, 1,  77, 2, 2, '{"paid_capital":"2000.00","expected_yield":"9.0%","contact_phone":"1380"}',                                        '2026-11-20 09:00:01'),
    (3, 1, 4, 1,  62, 3, 3, '{"paid_capital":"","expected_yield":"abc","contact_phone":"13800000004"}',                                       '2026-11-20 09:00:02');

-- 5条规则命中示例数据（问题项明细）
INSERT INTO check_issue (result_id, rule_id, rule_name, field_name, rule_desc, actual_value, expected_value, deduct_score, suggestion, create_time) VALUES
    (2, 3, 'disclose_date必填校验', 'disclose_date', '字段「disclose_date」为必填项', '', '非空', 15, '请补充披露日期数据', '2026-11-20 09:00:01'),
    (2, 4, 'contact_phone格式校验', 'contact_phone', '字段「contact_phone」格式不符合规范', '1380', '^1\\d{10}$', 8, '联系电话应为11位手机号', '2026-11-20 09:00:01'),
    (3, 1, 'paid_capital必填校验', 'paid_capital', '字段「paid_capital」为必填项', '', '非空', 15, '请补充实缴资本数据', '2026-11-20 09:00:02'),
    (3, 2, 'expected_yield格式校验', 'expected_yield', '字段「expected_yield」格式不符合规范', 'abc', '^(0|[1-9]\\d?)(\\.\\d{1,2})?%?$', 8, '预期收益率应为百分比数字，如 8.5%', '2026-11-20 09:00:02'),
    (3, 3, 'disclose_date必填校验', 'disclose_date', '字段「disclose_date」为必填项', '', '非空', 15, '请补充披露日期数据', '2026-11-20 09:00:02');

-- 执行日志
INSERT INTO check_log (batch_id, level, message, cost_time, create_time) VALUES
    (1, 'INFO', '合规检查完成，共3家机构：合格1/预警1/不合格1', 1523, '2026-11-20 09:00:02'),
    (1, 'INFO', '规则命中：disclose_date必填校验 命中2家机构', NULL, '2026-11-20 09:00:02');
