CREATE TABLE api_categories (id SMALLSERIAL PRIMARY KEY, name VARCHAR(60) NOT NULL UNIQUE);
INSERT INTO api_categories (name) VALUES ('Artificial Intelligence'), ('Weather'), ('Finance'), ('Maps and Location'),
    ('Education'), ('E-commerce'), ('Productivity'), ('Data and Analytics'), ('Developer Tools');
CREATE TABLE apis (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id UUID NOT NULL REFERENCES organizations,
    category_id SMALLINT NOT NULL REFERENCES api_categories,
    slug VARCHAR(60) NOT NULL UNIQUE CHECK (slug ~ '^[a-z0-9]+(-[a-z0-9]+)*$'),
    name VARCHAR(120) NOT NULL,
    description VARCHAR(2000) NOT NULL,
    status VARCHAR(10) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT','PENDING','PUBLISHED','REJECTED','SUSPENDED')),
    deleted_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX apis_org ON apis (organization_id);
CREATE INDEX apis_market ON apis (category_id, created_at) WHERE status = 'PUBLISHED' AND deleted_at IS NULL;
CREATE TABLE api_versions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    api_id UUID NOT NULL REFERENCES apis ON DELETE CASCADE,
    version VARCHAR(20) NOT NULL CHECK (version ~ '^v[0-9]+$'),
    base_url VARCHAR(500) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (api_id, version)
);
CREATE TABLE api_endpoints (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    version_id UUID NOT NULL REFERENCES api_versions ON DELETE CASCADE,
    method VARCHAR(6) NOT NULL CHECK (method IN ('GET','POST','PUT','PATCH','DELETE')),
    path VARCHAR(300) NOT NULL CHECK (path LIKE '/%'),
    description VARCHAR(500),
    UNIQUE (version_id, method, path)
);
