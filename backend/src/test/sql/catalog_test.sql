BEGIN;
INSERT INTO organizations (name) VALUES ('Acme');
INSERT INTO apis (organization_id, category_id, slug, name, description) SELECT id, 2, 'weather', 'W', 'd' FROM organizations;
INSERT INTO api_versions (api_id, version, base_url) SELECT id, 'v1', 'https://example.com' FROM apis;
DO $$ BEGIN
  ASSERT (SELECT status FROM apis) = 'DRAFT', 'new API must be a draft';
  BEGIN UPDATE apis SET slug = 'Bad Slug';
    RAISE EXCEPTION 'bad slug accepted'; EXCEPTION WHEN check_violation THEN NULL; END;
  BEGIN INSERT INTO api_versions (api_id, version, base_url) SELECT id, 'v1', 'x' FROM apis;
    RAISE EXCEPTION 'duplicate version accepted'; EXCEPTION WHEN unique_violation THEN NULL; END;
  BEGIN INSERT INTO api_endpoints (version_id, method, path) SELECT id, 'TRACE', '/a' FROM api_versions;
    RAISE EXCEPTION 'bad method accepted'; EXCEPTION WHEN check_violation THEN NULL; END;
END $$;
ROLLBACK;
