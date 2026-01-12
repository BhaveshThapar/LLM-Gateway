-- V001: Create organizations table
CREATE TABLE organizations (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(255) NOT NULL UNIQUE,
    monthly_budget DECIMAL(10,2),
    cache_enabled BOOLEAN DEFAULT TRUE,
    similarity_threshold DECIMAL(3,2) DEFAULT 0.95,
    created_at TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP NOT NULL DEFAULT NOW()
);

-- Insert default organization for MVP
INSERT INTO organizations (name, monthly_budget, cache_enabled, similarity_threshold)
VALUES ('Default Organization', 1000.00, TRUE, 0.95);
