-- V005: Create model_pricing table
CREATE TABLE model_pricing (
    id BIGSERIAL PRIMARY KEY,
    provider VARCHAR(50) NOT NULL,
    model VARCHAR(100) NOT NULL,
    input_price_per_1m_tokens DECIMAL(10,4) NOT NULL,
    output_price_per_1m_tokens DECIMAL(10,4) NOT NULL,
    effective_date DATE NOT NULL,
    CONSTRAINT uq_model_pricing UNIQUE(provider, model, effective_date)
);

CREATE INDEX idx_provider_model ON model_pricing(provider, model, effective_date DESC);

-- Seed January 2026 pricing data
INSERT INTO model_pricing (provider, model, input_price_per_1m_tokens, output_price_per_1m_tokens, effective_date) VALUES
('gemini', 'gemini-1.5-flash', 0.075, 0.30, '2026-01-01'),
('gemini', 'gemini-1.5-pro', 1.25, 5.00, '2026-01-01'),
('openai', 'gpt-3.5-turbo', 0.50, 1.50, '2026-01-01'),
('openai', 'gpt-4-turbo', 10.00, 30.00, '2026-01-01'),
('openai', 'gpt-4', 30.00, 60.00, '2026-01-01'),
('anthropic', 'claude-3-opus', 15.00, 75.00, '2026-01-01'),
('anthropic', 'claude-3-sonnet', 3.00, 15.00, '2026-01-01'),
('anthropic', 'claude-3-haiku', 0.25, 1.25, '2026-01-01');
