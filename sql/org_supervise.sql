-- =====================================================
-- 监管督办闭环 - 建表脚本（org_supervise 督办单）
-- 说明：仅新增督办单表；机构表在本项目为 sys_institution（任务中称 sys_org）。
-- 复用表：
--   sys_institution         机构（关联 org_id）
--   sys_user                用户（supervisor_id / receive_by / finish_by 存账号）
--   disclosure_data         披露数据主表（判断最后披露时间 / 是否新补报）
--   check_result            检查结果（判断是否已检查通过）
-- =====================================================
USE info_disclosure;

DROP TABLE IF EXISTS org_supervise;
CREATE TABLE org_supervise (
    id              BIGINT       NOT NULL AUTO_INCREMENT COMMENT '督办单ID',
    org_id          BIGINT       NOT NULL COMMENT '被督办机构ID(关联sys_institution.id)',
    org_name        VARCHAR(128) NOT NULL COMMENT '机构名称(冗余，便于列表展示)',
    supervisor_id   BIGINT       NULL COMMENT '发起监管员用户ID(关联sys_user.id)',
    supervisor_name VARCHAR(64)  NULL COMMENT '发起监管员账号',
    requirement     VARCHAR(500) NOT NULL COMMENT '督办要求',
    deadline        DATETIME     NOT NULL COMMENT '截止时间',
    remark          VARCHAR(500) NULL COMMENT '备注',
    status          TINYINT      NOT NULL DEFAULT 0 COMMENT '状态 0待接收 1已接收 2已完成',
    create_time     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '发起时间',
    receive_time    DATETIME     NULL COMMENT '接收时间',
    receive_by      VARCHAR(64)  NULL COMMENT '接收机构管理员账号',
    finish_time     DATETIME     NULL COMMENT '完成时间',
    finish_by       VARCHAR(64)  NULL COMMENT '完成机构管理员账号',
    PRIMARY KEY (id),
    KEY idx_org (org_id),
    KEY idx_status (status),
    KEY idx_create_time (create_time)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '监管督办单表';

-- 可选：给机构表加督办状态冗余字段（代码采用实时聚合，本字段可不执行）
ALTER TABLE sys_institution
    ADD COLUMN supervise_status TINYINT NOT NULL DEFAULT 0 COMMENT '督办状态 0无 1督办中 2已完成';

-- =====================================================
-- 示例数据：好莱坞(id=13)、熊出没总动员基地(id=15) 各一条督办单（待接收）
-- 说明：请确保 sys_institution 中存在 id=13 / id=15 的机构；若不存在，请替换为实际机构
-- =====================================================
INSERT INTO org_supervise
    (org_id, org_name, supervisor_id, supervisor_name, requirement, deadline, remark, status, create_time) VALUES
    (13, '好莱坞', 1, 'admin', '未按监管要求披露月度经营数据，请在截止日前补报信息披露并完成整改。', '2026-12-20 18:00:00', '逾期未披露，重点督办', 0, '2026-12-05 10:00:00'),
    (15, '熊出没总动员基地', 1, 'admin', '披露数据存在缺失字段，请补报完整披露信息并完成整改。', '2026-12-25 18:00:00', '披露字段缺失', 0, '2026-12-05 10:30:00');
