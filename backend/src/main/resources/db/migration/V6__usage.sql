CREATE TABLE usage_counters (
    subscription_id UUID NOT NULL REFERENCES subscriptions,
    period_start TIMESTAMPTZ NOT NULL,
    used INT NOT NULL CHECK (used >= 0),
    PRIMARY KEY (subscription_id, period_start)
);
CREATE TABLE api_usage_logs (
    id BIGSERIAL PRIMARY KEY,
    subscription_id UUID NOT NULL REFERENCES subscriptions,
    api_id UUID NOT NULL REFERENCES apis,
    api_key_id UUID NOT NULL REFERENCES api_keys,
    method VARCHAR(6) NOT NULL,
    path VARCHAR(300) NOT NULL,
    status SMALLINT NOT NULL,
    latency_ms INT NOT NULL CHECK (latency_ms >= 0),
    correlation_id UUID NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX usage_by_subscription ON api_usage_logs (subscription_id, created_at);
CREATE INDEX usage_by_api ON api_usage_logs (api_id, created_at);
