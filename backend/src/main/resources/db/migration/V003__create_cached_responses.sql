-- V003: Enable pgvector and create cached_responses table
CREATE EXTENSION IF NOT EXISTS vector;

CREATE TABLE cached_responses (
    id BIGSERIAL PRIMARY KEY,
    organization_id BIGINT NOT NULL REFERENCES organizations(id),
    cache_key VARCHAR(64) NOT NULL,
    embedding vector(768) NOT NULL,  -- Gemini text-embedding-004
    model VARCHAR(100) NOT NULL,
    temperature DECIMAL(3,2) NOT NULL,
    request_json JSONB NOT NULL,
    response_json JSONB NOT NULL,
    token_count INTEGER NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT NOW(),
    expires_at TIMESTAMP NOT NULL,
    access_count INTEGER DEFAULT 0,
    last_accessed_at TIMESTAMP,
    CONSTRAINT uq_cache_key_org UNIQUE(cache_key, organization_id)
);

-- Index for exact match lookup
CREATE INDEX idx_cache_key ON cached_responses(cache_key, organization_id, expires_at);

-- Index for semantic similarity search using HNSW (fast vector search)
CREATE INDEX idx_embedding ON cached_responses 
USING hnsw (embedding vector_cosine_ops);

-- Index for cleanup job
CREATE INDEX idx_expires_at ON cached_responses(expires_at);
