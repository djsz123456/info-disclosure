-- =====================================================
-- 机构入驻申请模块 - 建表脚本
-- org_apply：机构入驻申请表（游客提交 -> 监管员审核）
--
-- 信用代码说明：
--   统一社会信用代码由系统后台在「监管员同意入驻」时自动生成（18位：前4位字母/数字+14位数字，唯一），
--   前端不允许输入，org_apply 不存信用代码。
--   信用代码落地于机构表 sys_institution.credit_code（该表已有 credit_code 唯一字段，无需额外 ALTER）。
-- =====================================================
USE info_disclosure;

DROP TABLE IF EXISTS org_apply;
CREATE TABLE org_apply (
    id           BIGINT       NOT NULL AUTO_INCREMENT COMMENT '申请ID',
    org_name     VARCHAR(128) NOT NULL COMMENT '机构名称',
    legal_person VARCHAR(64)  NOT NULL COMMENT '法人姓名',
    id_card      VARCHAR(18)  NOT NULL COMMENT '法人身份证号(18位)',
    email        VARCHAR(128) NOT NULL COMMENT '联系邮箱(用于接收验证码)',
    password     VARCHAR(100) NULL COMMENT '初始密码(BCrypt加密，为空审核通过默认123456)',
    status       TINYINT      NOT NULL DEFAULT 0 COMMENT '状态 0待审核 1通过 2拒绝',
    reason       VARCHAR(255) NULL COMMENT '拒绝原因',
    org_id       BIGINT       NULL COMMENT '审核通过后生成的机构ID(关联sys_institution.id)',
    user_id      BIGINT       NULL COMMENT '审核通过后生成的用户ID(关联sys_user.id)',
    create_time  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '申请时间',
    PRIMARY KEY (id),
    KEY idx_status (status),
    KEY idx_email (email)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '机构入驻申请表';

-- 示例数据（1条待审核；信用代码在审核通过时才会生成，故此处不出现）
INSERT INTO org_apply
    (org_name, legal_person, id_card, email, password, status, create_time) VALUES
    ('示例金融信息服务有限公司', '张三', '110101199001011234', 'zhangsan@example.com', NULL, 0, '2026-11-10 10:00:00');
