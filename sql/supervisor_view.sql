-- =====================================================
-- 监管视图模块 - 数据说明（无新业务表，完全复用上游）
-- 说明：本模块只读聚合，不新增表；可选缓存表 supervisor_overview_cache 课设不建。
-- =====================================================
-- 复用表：
--   sys_institution         机构（对应本项目的「机构表」，任务中称 sys_org）
--   disclosure_data         真实披露数据主表（披露时间/机构）
--   disclosure_import_batch 披露导入批次（可追溯最后导入时间）
--   check_batch             检查批次
--   check_result            机构合规结果（score / status 1合格 2预警 3不合格）
--   check_issue             问题项（规则命中）
--
-- 关联逻辑（不建物理外键）：
--   check_result.org_id      -> sys_institution.id
--   check_result.batch_id    -> check_batch.id
--   check_issue.result_id    -> check_result.id
--   disclosure_data.institution_id -> sys_institution.id
--   disclosure_data.template_id    -> sys_template.id
-- =====================================================

-- 1) 机构合规状态统计（合格/预警/不合格 + 平均分，按最新批次）
SELECT r.org_id,
       o.org_name,
       r.score,
       r.status,
       r.issue_count,
       b.batch_no
FROM check_result r
JOIN sys_institution o ON o.id = r.org_id
JOIN check_batch b ON b.id = r.batch_id
WHERE r.batch_id = (SELECT id FROM check_batch ORDER BY create_time DESC LIMIT 1)
ORDER BY r.score DESC;

-- 2) 规则命中排行（TopN：命中机构数 + 命中率 + 平均扣分）
SELECT i.rule_name,
       i.field_name,
       COUNT(DISTINCT r.org_id)                         AS hit_count,
       ROUND(COUNT(DISTINCT r.org_id) * 100.0 / b.total_count, 1) AS hit_rate,
       ROUND(AVG(i.deduct_score), 2)                    AS avg_deduct
FROM check_issue i
JOIN check_result r ON i.result_id = r.id
JOIN check_batch b ON b.id = r.batch_id
WHERE r.batch_id = (SELECT id FROM check_batch ORDER BY create_time DESC LIMIT 1)
GROUP BY i.rule_name, i.field_name, b.total_count
ORDER BY hit_count DESC, avg_deduct DESC
LIMIT 10;

-- 3) 未披露机构（机构左连最新披露数据，无记录即为未披露）
SELECT o.id, o.org_name, MAX(d.create_time) AS last_disclose_time
FROM sys_institution o
LEFT JOIN disclosure_data d ON d.institution_id = o.id
WHERE o.status = 1 AND o.id <> 1
GROUP BY o.id, o.org_name
HAVING MAX(d.create_time) IS NULL;

-- 4) 机构 + 最新结果左连（已披露但无结果/不合格，用于「异常机构」判断）
SELECT o.id,
       o.org_name,
       r.score,
       r.status,
       d.last_time
FROM sys_institution o
LEFT JOIN (
    SELECT org_id, MAX(create_time) AS last_time
    FROM disclosure_data GROUP BY org_id
) d ON d.org_id = o.id
LEFT JOIN (
    SELECT r.org_id, r.score, r.status
    FROM check_result r
    WHERE r.batch_id = (SELECT id FROM check_batch ORDER BY create_time DESC LIMIT 1)
) r ON r.org_id = o.id
WHERE o.status = 1 AND o.id <> 1;
