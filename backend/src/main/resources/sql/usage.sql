SELECT l.id, l.created_at AS at, a.name AS api, l.method, l.path, l.status, l.latency_ms AS "ms", count(*) OVER () AS total
FROM api_usage_logs l JOIN subscriptions s ON s.id = l.subscription_id JOIN apis a ON a.id = l.api_id
WHERE (:scope = 'admin'
   OR (:scope = 'consumer' AND s.organization_id IN (SELECT organization_id FROM organization_members WHERE user_id = :user::uuid))
   OR (:scope = 'provider' AND a.organization_id IN (SELECT organization_id FROM organization_members WHERE user_id = :user::uuid)))
ORDER BY l.id DESC
LIMIT 20 OFFSET :page * 20
