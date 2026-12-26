WITH changed AS (
  UPDATE users u SET status = :status, updated_at = now()
  WHERE u.id = :id::uuid AND NOT EXISTS (SELECT 1 FROM user_roles r WHERE r.user_id = u.id AND r.role_id = 1)
  RETURNING u.id
), ended AS (
  UPDATE refresh_tokens SET revoked_at = now()
  WHERE :status = 'SUSPENDED' AND revoked_at IS NULL AND user_id IN (SELECT id FROM changed)
)
INSERT INTO audit_logs (actor_id, action, target) SELECT :actor::uuid, 'USER_' || :status, id::text FROM changed
