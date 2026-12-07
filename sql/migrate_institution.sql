-- =====================================================
-- 机构表 sys_institution 增量迁移脚本
-- 用途：旧结构 (id, name) 升级为机构管理模块所需的新结构
-- 说明：如果数据库尚未执行过最新版 init.sql，可用本脚本就地升级，
--       无需重建整库，已有数据不丢失。
-- =====================================================

USE info_disclosure;

-- 1. 旧字段 name 改名为 org_name（机构名称）
ALTER TABLE sys_institution
    CHANGE COLUMN name org_name VARCHAR(128) NOT NULL COMMENT '机构名称';

-- 2. 新增字段（credit_code 先允许为空，回填后再收紧）
ALTER TABLE sys_institution
    ADD COLUMN credit_code    VARCHAR(18)  NULL COMMENT '统一社会信用代码(前4位字母+后14位数字)',
    ADD COLUMN contact_person VARCHAR(32)  NULL COMMENT '联系人(6位数字编号)',
    ADD COLUMN phone          VARCHAR(32)  NULL COMMENT '联系电话',
    ADD COLUMN address        VARCHAR(255) NULL COMMENT '地址',
    ADD COLUMN status         TINYINT      NOT NULL DEFAULT 1 COMMENT '状态 1启用 0禁用',
    ADD COLUMN create_time    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    ADD COLUMN update_time    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间';

-- 3. 给已有机构补占位信用代码（ABCD + 14位id，避免加唯一键时失败）
UPDATE sys_institution
SET credit_code = CONCAT('ABCD', LPAD(id, 14, '0'))
WHERE credit_code IS NULL;

-- 4. 收紧 credit_code 为 NOT NULL，并加唯一索引
ALTER TABLE sys_institution
    MODIFY COLUMN credit_code VARCHAR(18) NOT NULL COMMENT '统一社会信用代码',
    ADD UNIQUE KEY uk_credit_code (credit_code);
