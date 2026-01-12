package io.llmgateway.service;

import io.llmgateway.model.dto.ChatCompletionResponse;

/**
 * Result of a proxy request with cache metadata
 */
public record ProxyResult(
    ChatCompletionResponse response,
    boolean cacheHit,
    String cacheType // "exact", "semantic", or null
) {
}
