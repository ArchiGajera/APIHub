BEGIN;
INSERT INTO users (id,name,email,password_hash) VALUES ('95000000-0000-0000-0000-000000000001','a','adm@x.io','x'), ('95000000-0000-0000-0000-000000000002','u','usr@x.io','x');
INSERT INTO user_roles VALUES ('95000000-0000-0000-0000-000000000001',1), ('95000000-0000-0000-0000-000000000002',3);
INSERT INTO refresh_tokens (user_id,token_hash,expires_at) VALUES ('95000000-0000-0000-0000-000000000002',repeat('c',64),now() + interval '1 day');
\set actor '''95000000-0000-0000-0000-000000000001'''
\set status '''SUSPENDED'''
\set id '''95000000-0000-0000-0000-000000000002'''
WITH changed AS (
  UPDATE users u SET status = :status, updated_at = now()
  WHERE u.id = :id::uuid AND NOT EXISTS (SELECT 1 FROM user_roles r WHERE r.user_id = u.id AND r.role_id = 1)
  RETURNING u.id
), ended AS (
  UPDATE refresh_tokens SET revoked_at = now()
  WHERE :status = 'SUSPENDED' AND revoked_at IS NULL AND user_id IN (SELECT id FROM changed)
)
INSERT INTO audit_logs (actor_id, action, target) SELECT :actor::uuid, 'USER_' || :status, id::text FROM changed;
\set status '''SUSPENDED'''
\set id '''95000000-0000-0000-0000-000000000001'''
WITH changed AS (
  UPDATE users u SET status = :status, updated_at = now()
  WHERE u.id = :id::uuid AND NOT EXISTS (SELECT 1 FROM user_roles r WHERE r.user_id = u.id AND r.role_id = 1)
  RETURNING u.id
), ended AS (
  UPDATE refresh_tokens SET revoked_at = now()
  WHERE :status = 'SUSPENDED' AND revoked_at IS NULL AND user_id IN (SELECT id FROM changed)
)
INSERT INTO audit_logs (actor_id, action, target) SELECT :actor::uuid, 'USER_' || :status, id::text FROM changed;
DO $$ BEGIN
  ASSERT (SELECT status FROM users WHERE id = '95000000-0000-0000-0000-000000000002') = 'SUSPENDED', 'user suspended';
  ASSERT (SELECT revoked_at IS NOT NULL FROM refresh_tokens WHERE user_id = '95000000-0000-0000-0000-000000000002'), 'session ended';
  ASSERT (SELECT status FROM users WHERE id = '95000000-0000-0000-0000-000000000001') = 'ACTIVE', 'admin protected';
  ASSERT (SELECT count(*) FROM audit_logs WHERE actor_id = '95000000-0000-0000-0000-000000000001') = 1, 'one audit row';
END $$;
ROLLBACK;
