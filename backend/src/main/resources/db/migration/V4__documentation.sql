CREATE TABLE api_documentation (
    version_id UUID PRIMARY KEY REFERENCES api_versions ON DELETE CASCADE,
    spec TEXT NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
