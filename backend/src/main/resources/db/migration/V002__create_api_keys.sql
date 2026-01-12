-- V002: Create api_keys table
CREATE TABLE api_keys (
    id BIGSERIAL PRIMARY KEY,
    organization_id BIGINT NOT NULL REFERENCES organizations(id),
    key_hash VARCHAR(64) NOT NULL UNIQUE,
    name VARCHAR(255) NOT NULL,
    is_active BOOLEAN DEFAULT TRUE,
    rate_limit_per_minute INTEGER DEFAULT 60,
    created_at TIMESTAMP NOT NULL DEFAULT NOW(),
    last_used_at TIMESTAMP,
    expires_at TIMESTAMP
);

CREATE INDEX idx_key_hash ON api_keys(key_hash);
CREATE INDEX idx_org_keys ON api_keys(organization_id, is_active);

-- Insert test API key (hash of "test-key-123")
-- In production, use proper key generation and hashing
INSERT INTO api_keys (organization_id, key_hash, name, is_active)
VALUES (
    1,
    'a665a45920422f9d417e4867efdc4fb8a04a1f3fff1fa07e998e86f7f7a27ae3',  -- SHA-256 of "test-key-123"
    'Test API Key',
    TRUE
);
