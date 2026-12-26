CREATE TABLE notifications (
    id BIGSERIAL PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES users ON DELETE CASCADE,
    message VARCHAR(300) NOT NULL,
    read_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX notifications_user ON notifications (user_id, id DESC);
-- demonstration billing only: no payment is ever taken
CREATE TABLE invoices (
    id BIGSERIAL PRIMARY KEY,
    subscription_id UUID NOT NULL REFERENCES subscriptions,
    amount_cents INT NOT NULL CHECK (amount_cents >= 0),
    status VARCHAR(20) NOT NULL DEFAULT 'SIMULATED_PAID',
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE FUNCTION notify_org(org UUID, msg TEXT) RETURNS void LANGUAGE sql AS $$
    INSERT INTO notifications (user_id, message) SELECT user_id, left(msg, 300) FROM organization_members WHERE organization_id = org
$$;

CREATE FUNCTION on_subscription() RETURNS trigger LANGUAGE plpgsql AS $$
DECLARE a apis%ROWTYPE;
BEGIN
    SELECT * INTO a FROM apis WHERE id = NEW.api_id;
    PERFORM notify_org(NEW.organization_id, 'Subscription activated: ' || a.name);
    PERFORM notify_org(a.organization_id, 'New subscriber for ' || a.name);
    INSERT INTO invoices (subscription_id, amount_cents) SELECT NEW.id, price_cents FROM subscription_plans WHERE id = NEW.plan_id;
    RETURN NEW;
END $$;
CREATE TRIGGER subscription_created AFTER INSERT ON subscriptions FOR EACH ROW EXECUTE FUNCTION on_subscription();

CREATE FUNCTION on_key() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    IF TG_OP = 'INSERT' THEN
        INSERT INTO notifications (user_id, message) VALUES (NEW.user_id, 'API key created: ' || NEW.prefix);
    ELSIF OLD.revoked_at IS NULL AND NEW.revoked_at IS NOT NULL THEN
        INSERT INTO notifications (user_id, message) VALUES (NEW.user_id, 'API key revoked: ' || NEW.prefix);
    END IF;
    RETURN NEW;
END $$;
CREATE TRIGGER key_changed AFTER INSERT OR UPDATE OF revoked_at ON api_keys FOR EACH ROW EXECUTE FUNCTION on_key();

CREATE FUNCTION on_review() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    IF OLD.status = 'PENDING' AND NEW.status IN ('PUBLISHED', 'REJECTED') THEN
        PERFORM notify_org(NEW.organization_id, NEW.name || CASE NEW.status WHEN 'PUBLISHED' THEN ' was approved' ELSE ' was rejected' END);
    END IF;
    RETURN NEW;
END $$;
CREATE TRIGGER api_reviewed AFTER UPDATE OF status ON apis FOR EACH ROW EXECUTE FUNCTION on_review();

CREATE FUNCTION on_usage() RETURNS trigger LANGUAGE plpgsql AS $$
DECLARE s RECORD;
BEGIN
    SELECT sub.organization_id, a.name, p.monthly_quota AS quota INTO s FROM subscriptions sub
        JOIN apis a ON a.id = sub.api_id JOIN subscription_plans p ON p.id = sub.plan_id WHERE sub.id = NEW.subscription_id;
    IF NEW.used = s.quota THEN PERFORM notify_org(s.organization_id, 'Monthly quota used up: ' || s.name);
    ELSIF NEW.used = ceil(s.quota * 0.8) THEN PERFORM notify_org(s.organization_id, '80% of monthly quota used: ' || s.name);
    END IF;
    RETURN NEW;
END $$;
CREATE TRIGGER quota_alert AFTER INSERT OR UPDATE OF used ON usage_counters FOR EACH ROW EXECUTE FUNCTION on_usage();
