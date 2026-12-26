# Database
UUID primary keys, created_at/updated_at on mutable tables, Flyway migrations.
```mermaid
erDiagram
 users ||--o{ user_roles : has
 roles ||--o{ user_roles : grants
 users ||--o{ refresh_tokens : owns
 users ||--o{ organization_members : joins
 organizations ||--o{ organization_members : has
 organizations ||--o{ apis : publishes
 api_categories ||--o{ apis : groups
 apis ||--o{ api_tags : tagged
 apis ||--o{ api_reviews : receives
 apis ||--o{ api_versions : has
 api_versions ||--o{ api_endpoints : exposes
 api_versions ||--o| api_documentation : documents
 apis ||--o{ subscription_plans : offers
 subscription_plans ||--o{ subscriptions : selected
 organizations ||--o{ subscriptions : holds
 subscriptions ||--o{ api_keys : authorizes
 subscriptions ||--o{ usage_counters : meters
 api_keys ||--o{ api_usage_logs : produces
 subscriptions ||--o{ invoices : billed
 invoices ||--o{ billing_records : contains
 users ||--o{ notifications : receives
 users ||--o{ audit_logs : performs
```
Constraints: unique users.email, apis.slug, (api_id, version), (version_id, method, path), api_keys.key_hash, (subscription_id, period_start); one active subscription per (organization, api).
Indexes: api_usage_logs (subscription_id, created_at) and (api_id, created_at).
Secrets: API keys and refresh tokens hashed; upstream credentials AES-GCM encrypted with a key from the environment.
Retention: APIs and users are soft-deleted; no request or response bodies logged.
Omitted: api_permissions (access follows the subscription), rate_limit_records (Redis), gateway_request_metrics (queried from usage logs).
