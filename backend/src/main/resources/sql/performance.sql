SELECT a.name AS api, count(*) AS requests, round(avg(l.latency_ms)) AS "avgMs",
       round(percentile_cont(0.95) WITHIN GROUP (ORDER BY l.latency_ms)) AS "p95Ms",
       count(*) FILTER (WHERE l.status >= 500) AS "serverErrors"
FROM api_usage_logs l JOIN subscriptions s ON s.id = l.subscription_id JOIN apis a ON a.id = l.api_id
WHERE (:scope = 'admin'
   OR (:scope = 'consumer' AND s.organization_id IN (SELECT organization_id FROM organization_members WHERE user_id = :user::uuid))
   OR (:scope = 'provider' AND a.organization_id IN (SELECT organization_id FROM organization_members WHERE user_id = :user::uuid))) AND l.created_at >= now() - make_interval(days => :days)
GROUP BY a.id, a.name
ORDER BY requests DESC
