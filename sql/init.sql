-- =====================================================
-- 互联网金融机构信息披露合规检查系统 - 数据库初始化脚本
-- =====================================================

CREATE DATABASE IF NOT EXISTS info_disclosure DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
USE info_disclosure;

-- 机构表（机构管理 + 用户所属机构共用一张表）
DROP TABLE IF EXISTS sys_institution;
CREATE TABLE sys_institution (
    id             BIGINT       NOT NULL AUTO_INCREMENT COMMENT '机构ID',
    org_name       VARCHAR(128) NOT NULL COMMENT '机构名称',
    credit_code    VARCHAR(18)  NOT NULL COMMENT '统一社会信用代码(前4位字母+后14位数字)',
    contact_person VARCHAR(32)  NULL COMMENT '联系人(6位数字编号)',
    phone          VARCHAR(32)  NULL COMMENT '联系电话',
    address        VARCHAR(255) NULL COMMENT '地址',
    status         TINYINT      NOT NULL DEFAULT 1 COMMENT '状态 1启用 0禁用',
    create_time    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_credit_code (credit_code)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '机构表';

-- 用户表
DROP TABLE IF EXISTS sys_user;
CREATE TABLE sys_user (
    id             BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    username       VARCHAR(64)  NOT NULL COMMENT '账号',
    password       VARCHAR(100) NOT NULL COMMENT '密码(BCrypt加密)',
    role           VARCHAR(32)  NOT NULL COMMENT '角色 REGULATOR监管员 / INSTITUTION_ADMIN机构管理员',
    institution_id BIGINT       NULL COMMENT '机构ID(关联sys_institution.id)',
    status         TINYINT      NOT NULL DEFAULT 1 COMMENT '状态 1启用 0禁用',
    create_time    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_username (username),
    KEY idx_institution (institution_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '系统用户表';

-- 机构测试数据
INSERT INTO sys_institution (id, org_name, credit_code, contact_person, phone, address, status) VALUES
    (1, '监管总局',  'ABCD00000000000001', '100001', '010-12345678', '北京市西城区金融大街', 1),
    (2, '示例机构A', 'ABCD00000000000002', '100002', '13800000002', '上海市浦东新区',       1),
    (3, '示例机构B', 'ABCD00000000000003', '100003', '13800000003', '深圳市南山区',         1);

-- 用户测试数据（密码均为 123456，BCrypt 加密后存储）
INSERT INTO sys_user (username, password, role, institution_id, status) VALUES
    ('20240110', '$2a$10$KagjOug3QSQTWITB0tHAW..nTpKrFpWKsV1o.yiekPIgdshVQEOE6', 'REGULATOR',         1, 1),
    ('admin',    '$2a$10$KagjOug3QSQTWITB0tHAW..nTpKrFpWKsV1o.yiekPIgdshVQEOE6', 'REGULATOR',         1, 1),
    ('org_a',    '$2a$10$KagjOug3QSQTWITB0tHAW..nTpKrFpWKsV1o.yiekPIgdshVQEOE6', 'INSTITUTION_ADMIN', 2, 1),
    ('org_b',    '$2a$10$KagjOug3QSQTWITB0tHAW..nTpKrFpWKsV1o.yiekPIgdshVQEOE6', 'INSTITUTION_ADMIN', 3, 0);

-- 操作日志表
DROP TABLE IF EXISTS sys_operation_log;
CREATE TABLE sys_operation_log (
    id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    username    VARCHAR(64)  NOT NULL COMMENT '操作人账号',
    type        VARCHAR(32)  NOT NULL COMMENT '操作类型 LOGIN/ADD_USER/EDIT_USER/DELETE_USER/CHANGE_PWD/ADD_INST/EDIT_INST/DELETE_INST/EXPORT/ADD_TEMPLATE/EDIT_TEMPLATE/DELETE_TEMPLATE/TEMPLATE_STATUS/EXECUTE_CHECK/DELETE_CHECK/GENERATE_VERSION/DELETE_VERSION',
    detail      VARCHAR(255) NULL COMMENT '操作详情',
    create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '操作时间',
    PRIMARY KEY (id),
    KEY idx_username (username),
    KEY idx_type (type),
    KEY idx_create_time (create_time)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '操作日志表';

INSERT INTO sys_operation_log (username, type, detail, create_time) VALUES
    ('admin', 'LOGIN',      '登录成功',            '2026-10-13 09:00:00'),
    ('admin', 'ADD_USER',   '新增用户:org_c',       '2026-10-13 09:10:00'),
    ('org_a', 'LOGIN',      '登录成功',            '2026-10-13 09:20:00'),
    ('admin', 'EDIT_USER',  '编辑用户:org_a',       '2026-10-13 09:30:00');
-- 互联网金融机构表
CREATE TABLE `if_org` (
                          `id` BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键ID',
                          `org_code` VARCHAR(64) NOT NULL COMMENT '机构编码',
                          `org_name` VARCHAR(128) NOT NULL COMMENT '机构名称',
                          `org_type` VARCHAR(32) DEFAULT NULL COMMENT '机构类型',
                          `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP,
                          `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
                          `del_flag` TINYINT DEFAULT 0 COMMENT '删除标记 0未删 1删除',
                          UNIQUE KEY uk_org_code(`org_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='互金机构基础信息';

-- 机构披露信息表（导入的原始披露数据）
CREATE TABLE `if_disclosure_data` (
                                      `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
                                      `org_id` BIGINT NOT NULL COMMENT '机构ID',
                                      `report_period` VARCHAR(32) NOT NULL COMMENT '披露报告期',
                                      `paid_capital` VARCHAR(64) DEFAULT NULL COMMENT '实缴资本',
                                      `expected_yield` DECIMAL(10,4) DEFAULT NULL COMMENT '产品预期收益率',
                                      `disclose_date` DATE DEFAULT NULL COMMENT '披露日期',
                                      `raw_content` TEXT COMMENT '原始披露文本',
                                      `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP,
                                      `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
                                      `del_flag` TINYINT DEFAULT 0,
                                      KEY idx_org_period(`org_id`,`report_period`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='机构披露原始数据';

-- 合规检查任务主表
CREATE TABLE `if_compliance_task` (
                                      `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
                                      `org_id` BIGINT NOT NULL COMMENT '机构id',
                                      `task_name` VARCHAR(128) NOT NULL COMMENT '任务名称',
                                      `task_status` TINYINT DEFAULT 0 COMMENT '0待检查 1已完成',
                                      `total_score` INT DEFAULT 100 COMMENT '合规总分100分制',
                                      `check_time` DATETIME DEFAULT NULL COMMENT '检查完成时间',
                                      `create_by` VARCHAR(64) DEFAULT NULL,
                                      `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP,
                                      `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
                                      `del_flag` TINYINT DEFAULT 0
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='合规检查任务';

-- 合规扣分明细表【核心】
CREATE TABLE `if_compliance_detail` (
                                        `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
                                        `task_id` BIGINT NOT NULL COMMENT '关联检查任务id',
                                        `check_dimension` VARCHAR(64) NOT NULL COMMENT '检查维度：必填缺失/数据异常/格式错误/逾期未披露',
                                        `field_name` VARCHAR(64) NOT NULL COMMENT '字段名：paid_capital实缴资本等',
                                        `field_desc` VARCHAR(128) NOT NULL COMMENT '字段中文名称',
                                        `original_value` VARCHAR(512) DEFAULT NULL COMMENT '原值',
                                        `deduct_score` INT NOT NULL DEFAULT 0 COMMENT '扣分数值',
                                        `suggestion` TEXT NOT NULL COMMENT '标准化整改建议',
                                        `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP,
                                        `del_flag` TINYINT DEFAULT 0,
                                        KEY idx_task_id(`task_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='合规扣分明细&整改建议';

-- 合规规则配置表（配置每条规则扣分）
CREATE TABLE `if_compliance_rule` (
                                      `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
                                      `rule_code` VARCHAR(64) NOT NULL COMMENT '规则编码',
                                      `check_dimension` VARCHAR(64) NOT NULL COMMENT '检查维度',
                                      `field_name` VARCHAR(64) NOT NULL COMMENT '字段名',
                                      `deduct_score` INT NOT NULL COMMENT '单次扣分',
                                      `rule_desc` VARCHAR(256) NOT NULL COMMENT '规则描述',
                                      `enable` TINYINT DEFAULT 1 COMMENT '是否启用 1启用',
                                      `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP,
                                      `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
                                      UNIQUE KEY uk_rule_code(`rule_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='合规扣分规则配置';

-- 初始化基础规则数据
INSERT INTO `if_compliance_rule` (`rule_code`,`check_dimension`,`field_name`,git push -u origin main`deduct_score`,`rule_desc`,`enable`) VALUES
                                                                                                                      ('R001','必填字段缺失','paid_capital',5,'实缴资本为披露必填项，缺失扣5分',1),
                                                                                                                      ('R002','数据异常','expected_yield',8,'预期收益率大于15%判定为畸高，扣8分',1),
                                                                                                                      ('R003','逾期未披露','disclose_date',10,'报告期截止后超过30日未披露，扣10分',1),
    node_modules/                                ('R004','格式错误','paid_capital',3,'实缴资本格式非数字，扣3分',1);