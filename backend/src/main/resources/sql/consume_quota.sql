INSERT INTO usage_counters AS c (subscription_id, period_start, used)
VALUES (:sub::uuid, :period::timestamptz, 1)
ON CONFLICT (subscription_id, period_start) DO UPDATE SET used = c.used + 1 WHERE c.used < :quota
RETURNING used
