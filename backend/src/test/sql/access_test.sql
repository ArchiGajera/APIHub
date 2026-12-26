BEGIN;
INSERT INTO organizations (name) VALUES ('AccessOrg');
INSERT INTO apis (organization_id, category_id, slug, name, description)
 SELECT id, 1, v, v, v FROM organizations, (VALUES ('acc-a'), ('acc-b')) t(v) WHERE organizations.name = 'AccessOrg';
INSERT INTO subscription_plans (api_id, name, price_cents, monthly_quota, rate_per_minute) SELECT id, 'Free', 0, 10, 5 FROM apis WHERE slug = 'acc-a';
INSERT INTO subscriptions (organization_id, api_id, plan_id) SELECT a.organization_id, a.id, p.id FROM apis a JOIN subscription_plans p ON p.api_id = a.id WHERE a.slug = 'acc-a';
DO $$ BEGIN
  BEGIN INSERT INTO subscriptions (organization_id, api_id, plan_id) SELECT organization_id, api_id, plan_id FROM subscriptions;
    RAISE EXCEPTION 'second active subscription accepted'; EXCEPTION WHEN unique_violation THEN NULL; END;
  BEGIN INSERT INTO subscriptions (organization_id, api_id, plan_id)
      SELECT a.organization_id, a.id, p.id FROM apis a, subscription_plans p WHERE a.slug = 'acc-b';
    RAISE EXCEPTION 'plan of another API accepted'; EXCEPTION WHEN foreign_key_violation THEN NULL; END;
  BEGIN UPDATE subscription_plans SET monthly_quota = 0;
    RAISE EXCEPTION 'zero quota accepted'; EXCEPTION WHEN check_violation THEN NULL; END;
END $$;
ROLLBACK;
