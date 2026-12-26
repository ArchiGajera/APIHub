-- Run after all migrations; any failed check aborts.
BEGIN;
INSERT INTO users (name,email,password_hash) VALUES ('A','a@example.com','x');
DO $$ BEGIN
  BEGIN INSERT INTO users (name,email,password_hash) VALUES ('B','A@Example.com','x');
    RAISE EXCEPTION 'duplicate email accepted'; EXCEPTION WHEN unique_violation THEN NULL; END;
  BEGIN INSERT INTO users (name,email,password_hash,status) VALUES ('C','c@example.com','x','BAD');
    RAISE EXCEPTION 'bad status accepted'; EXCEPTION WHEN check_violation THEN NULL; END;
  BEGIN INSERT INTO user_roles SELECT id, 9 FROM users;
    RAISE EXCEPTION 'unknown role accepted'; EXCEPTION WHEN foreign_key_violation THEN NULL; END;
  ASSERT (SELECT count(*) FROM roles) = 3, 'roles not seeded';
END $$;
ROLLBACK;
