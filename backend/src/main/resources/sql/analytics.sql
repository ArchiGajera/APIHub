WITH orgs AS (SELECT organization_id AS id FROM organization_members WHERE user_id = :user::uuid),
subs AS (
  SELECT s.id, s.organization_id, p.name AS plan, s.status, s.starts_at, a.name AS api, p.price_cents, p.monthly_quota
  FROM subscriptions s JOIN apis a ON a.id = s.api_id JOIN subscription_plans p ON p.id = s.plan_id
  WHERE :scope = 'admin'
     OR (:scope = 'consumer' AND s.organization_id IN (SELECT id FROM orgs))
     OR (:scope = 'provider' AND a.organization_id IN (SELECT id FROM orgs))
),
logs AS (
  SELECT l.created_at, l.method, l.path, l.status, l.latency_ms, subs.api
  FROM api_usage_logs l JOIN subs ON subs.id = l.subscription_id
  WHERE l.created_at >= now() - make_interval(days => :days)
)
SELECT json_build_object(
  'total', (SELECT count(*) FROM logs),
  'failed', (SELECT count(*) FROM logs WHERE status >= 400),
  'avgMs', (SELECT coalesce(round(avg(latency_ms)), 0) FROM logs),
  'subscriptions', (SELECT count(*) FROM subs WHERE status = 'ACTIVE'),
  'monthlyCents', (SELECT coalesce(sum(price_cents), 0) FROM subs WHERE status = 'ACTIVE'),
  'subscribers', (SELECT count(DISTINCT organization_id) FROM subs WHERE status = 'ACTIVE'),
  'plans', (SELECT coalesce(json_agg(x), '[]') FROM (
      SELECT api, plan, count(*) AS total FROM subs WHERE status = 'ACTIVE' GROUP BY api, plan ORDER BY api, plan) x),
  'platform', CASE WHEN :scope = 'admin' THEN json_build_object(
      'users', (SELECT count(*) FROM users),
      'providers', (SELECT count(*) FROM user_roles WHERE role_id = 2),
      'consumers', (SELECT count(*) FROM user_roles WHERE role_id = 3),
      'publishedApis', (SELECT count(*) FROM apis WHERE status = 'PUBLISHED' AND deleted_at IS NULL),
      'categories', (SELECT coalesce(json_agg(k), '[]') FROM (
          SELECT c.name, count(*) AS total FROM apis a JOIN api_categories c ON c.id = a.category_id
          WHERE a.status = 'PUBLISHED' AND a.deleted_at IS NULL GROUP BY c.name ORDER BY count(*) DESC, c.name) k)) END,
  'daily', (SELECT coalesce(json_agg(d ORDER BY d.day), '[]') FROM (
      SELECT (created_at AT TIME ZONE 'UTC')::date AS day, count(*) AS total, count(*) FILTER (WHERE status >= 400) AS failed
      FROM logs GROUP BY 1) d),
  'endpoints', (SELECT coalesce(json_agg(e), '[]') FROM (
      SELECT api, method, path, count(*) AS total, round(avg(latency_ms)) AS "avgMs"
      FROM logs GROUP BY api, method, path ORDER BY count(*) DESC, path LIMIT 10) e),
  'recent', (SELECT coalesce(json_agg(r), '[]') FROM (
      SELECT created_at AS at, api, method, path, status FROM logs ORDER BY created_at DESC LIMIT 20) r),
  'quotas', (SELECT coalesce(json_agg(q), '[]') FROM (
      SELECT subs.id, subs.api, subs.monthly_quota AS quota, coalesce(c.used, 0) AS used FROM subs
      LEFT JOIN usage_counters c ON c.subscription_id = subs.id AND c.period_start = (
          SELECT max((subs.starts_at AT TIME ZONE 'UTC' + make_interval(months => k)) AT TIME ZONE 'UTC')
          FROM generate_series(0, 600) k
          WHERE (subs.starts_at AT TIME ZONE 'UTC' + make_interval(months => k)) AT TIME ZONE 'UTC' <= now())
      WHERE subs.status = 'ACTIVE' AND :scope = 'consumer') q)
)::text
