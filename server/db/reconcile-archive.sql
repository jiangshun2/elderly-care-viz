-- 档案统计对账：按社区输出卡片口径的全量值（最后一行 ALL 为全站）
-- 用法：mysql --default-character-set=utf8mb4 -h127.0.0.1 -P3310 -uroot eldercare < server/db/reconcile-archive.sql
SELECT COALESCE(e.community_id, 'ALL') AS scope,
       COUNT(*) AS total,
       SUM(e.living = '独居') AS alone,
       SUM(e.device_bound = '已绑定') AS device_bound,
       SUM(CASE WHEN COALESCE(ec.chronic_count, 0) >= 2 THEN 1 ELSE 0 END) AS multi_chronic,
       SUM(e.archived) AS archived,
       SUM(e.monitored) AS monitored,
       SUM(e.abnormal_flag) AS abnormal,
       SUM(e.risk_level IN ('高风险', '极高风险')) AS high_risk
FROM elder e
LEFT JOIN (
  SELECT elder_id, COUNT(DISTINCT chronic_name) AS chronic_count
  FROM elder_chronic GROUP BY elder_id
) ec ON ec.elder_id = e.id
GROUP BY e.community_id WITH ROLLUP
ORDER BY scope;
