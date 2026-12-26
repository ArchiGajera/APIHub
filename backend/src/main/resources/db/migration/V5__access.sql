CREATE TABLE subscription_plans (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    api_id UUID NOT NULL REFERENCES apis,
    name VARCHAR(40) NOT NULL,
    price_cents INT NOT NULL CHECK (price_cents >= 0),
    monthly_quota INT NOT NULL CHECK (monthly_quota > 0),
    rate_per_minute INT NOT NULL CHECK (rate_per_minute > 0),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (api_id, name), UNIQUE (id, api_id)
);
CREATE TABLE subscriptions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id UUID NOT NULL REFERENCES organizations,
    api_id UUID NOT NULL REFERENCES apis,
    plan_id UUID NOT NULL,
    status VARCHAR(10) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE','CANCELLED')),
    starts_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    ends_at TIMESTAMPTZ,
    FOREIGN KEY (plan_id, api_id) REFERENCES subscription_plans (id, api_id)
);
CREATE UNIQUE INDEX one_active_subscription ON subscriptions (organization_id, api_id) WHERE status = 'ACTIVE';
CREATE TABLE api_keys (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    subscription_id UUID NOT NULL REFERENCES subscriptions,
    user_id UUID NOT NULL REFERENCES users,
    key_hash CHAR(64) NOT NULL UNIQUE,
    prefix VARCHAR(16) NOT NULL,
    expires_at TIMESTAMPTZ,
    revoked_at TIMESTAMPTZ,
    last_used_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX api_keys_subscription ON api_keys (subscription_id);
