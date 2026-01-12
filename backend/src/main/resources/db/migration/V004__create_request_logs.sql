-- V004: Create request_logs table
CREATE TABLE request_logs (
    id BIGSERIAL PRIMARY KEY,
    organization_id BIGINT NOT NULL REFERENCES organizations(id),
    api_key_id BIGINT NOT NULL REFERENCES api_keys(id),
    
    -- Request details
    model_requested VARCHAR(100) NOT NULL,
    model_used VARCHAR(100) NOT NULL,
    provider VARCHAR(50) NOT NULL,
    temperature DECIMAL(3,2),
    max_tokens INTEGER,
    
    -- Response details
    input_tokens INTEGER NOT NULL,
    output_tokens INTEGER NOT NULL,
    total_tokens INTEGER NOT NULL,
    
    -- Cost tracking
    cost DECIMAL(10,6) NOT NULL,
    cost_saved DECIMAL(10,6) DEFAULT 0,
    
    -- Cache details
    cache_hit BOOLEAN DEFAULT FALSE,
    cache_type VARCHAR(20),
    similarity_score DECIMAL(5,4),
    
    -- Performance
    latency_ms INTEGER NOT NULL,
    ttft_ms INTEGER,
    
    -- Status
    status_code INTEGER NOT NULL,
    error_message TEXT,
    
    -- Custom tags
    tags JSONB,
    
    -- Timestamps
    created_at TIMESTAMP NOT NULL DEFAULT NOW()
);

-- Indexes for analytics queries
CREATE INDEX idx_org_created ON request_logs(organization_id, created_at DESC);
CREATE INDEX idx_api_key_created ON request_logs(api_key_id, created_at DESC);
CREATE INDEX idx_cost ON request_logs(cost DESC);
CREATE INDEX idx_tags ON request_logs USING GIN(tags);
CREATE INDEX idx_cache_hit ON request_logs(cache_hit, created_at DESC);
CREATE INDEX idx_provider ON request_logs(provider, created_at DESC);
