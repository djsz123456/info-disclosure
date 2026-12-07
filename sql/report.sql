-- =====================================================
-- 合规结果输出模块 - 建表脚本（仅新增报告记录表，复用引擎表）
-- 说明：
--   本模块只读复用引擎结果，不重复执行检查。
--   复用表：check_batch（批次）、check_result（机构结果）、check_issue（问题项）。
--   新增表：check_report_record（报告生成记录，可选，用于溯源导出操作）。
-- 关联（仅逻辑外键，不建物理外键约束）：
--   check_report_record.batch_id -> check_batch.id
--   check_report_record.org_id   -> sys_institution.id（汇总报告为空）
--   check_result.batch_id        -> check_batch.id
--   check_result.org_id          -> sys_institution.id
--   check_issue.result_id        -> check_result.id
-- =====================================================
USE info_disclosure;

DROP TABLE IF EXISTS check_report_record;
CREATE TABLE check_report_record (
    id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '报告记录ID',
    batch_id    BIGINT       NOT NULL COMMENT '检查批次ID(关联check_batch.id)',
    org_id      BIGINT       NULL COMMENT '机构ID(关联sys_institution.id，汇总报告为空)',
    report_type VARCHAR(16)  NOT NULL DEFAULT 'DETAIL' COMMENT '报告类型 SUMMARY汇总/DETAIL单机构',
    file_path   VARCHAR(255) NULL COMMENT '文件路径(课设仅记录文件名)',
    create_by   VARCHAR(64)  NULL COMMENT '生成人账号',
    create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '生成时间',
    PRIMARY KEY (id),
    KEY idx_batch (batch_id),
    KEY idx_org (org_id),
    KEY idx_create_time (create_time)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '合规报告生成记录表';

-- 示例数据：无需新插，直接复用引擎示例批次/结果（见 check_engine.sql）
