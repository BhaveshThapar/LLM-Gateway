package io.llmgateway.service;

import io.llmgateway.model.dto.ChatCompletionRequest;
import io.llmgateway.model.dto.ChatCompletionResponse;
import io.llmgateway.model.entity.ApiKey;
import io.llmgateway.model.entity.RequestLog;
import io.llmgateway.provider.GeminiAdapter;
import io.llmgateway.repository.RequestLogRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.math.BigDecimal;

/**
 * Core proxy service that orchestrates request handling
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ProxyService {

  private final GeminiAdapter geminiAdapter;
  private final CostCalculationService costCalculationService;
  private final RequestLogRepository requestLogRepository;
  private final CacheService cacheService;

  @Transactional
  public ProxyResult handleRequest(ChatCompletionRequest request, ApiKey apiKey) throws IOException {
    long startTime = System.currentTimeMillis();

    try {
      // Check cache first (3-tier: Redis → PostgreSQL semantic → miss)
      var cacheHit = cacheService.checkCache(request, apiKey);
      if (cacheHit.isPresent()) {
        log.info("Cache HIT ({}) for request", cacheHit.get().cacheType());
        ChatCompletionResponse response = cacheHit.get().response();

        // Calculate cost that would have been incurred
        BigDecimal cost = costCalculationService.calculateCost(
            "gemini",
            request.getModel(),
            response.getUsage().getPromptTokens(),
            response.getUsage().getCompletionTokens());

        // Log request with cache hit
        long latency = System.currentTimeMillis() - startTime;
        logRequest(apiKey, request, response, cost, latency, true, cacheHit.get().cacheType());

        return new ProxyResult(response, true, cacheHit.get().cacheType());
      }

      // Cache miss - call Gemini
      log.info("Cache MISS - calling Gemini API");
      ChatCompletionResponse response = geminiAdapter.execute(request);

      // Calculate cost
      BigDecimal cost = costCalculationService.calculateCost(
          "gemini",
          request.getModel(),
          response.getUsage().getPromptTokens(),
          response.getUsage().getCompletionTokens());

      // Cache the response for future requests
      cacheService.cacheResponse(request, response, apiKey);

      // Log request
      long latency = System.currentTimeMillis() - startTime;
      logRequest(apiKey, request, response, cost, latency, false, null);

      return new ProxyResult(response, false, null);

    } catch (IOException e) {
      // Log error
      long latency = System.currentTimeMillis() - startTime;
      logError(apiKey, request, e, latency);
      throw e;
    }
  }

  private void logRequest(ApiKey apiKey, ChatCompletionRequest request,
      ChatCompletionResponse response, BigDecimal cost,
      long latency, boolean cacheHit, String cacheType) {
    RequestLog log = RequestLog.builder()
        .organization(apiKey.getOrganization())
        .apiKey(apiKey)
        .modelRequested(request.getModel())
        .modelUsed(response.getModel())
        .provider("gemini")
        .temperature(request.getTemperature())
        .maxTokens(request.getMaxTokens())
        .inputTokens(response.getUsage().getPromptTokens())
        .outputTokens(response.getUsage().getCompletionTokens())
        .totalTokens(response.getUsage().getTotalTokens())
        .cost(cost)
        .costSaved(cacheHit ? cost : BigDecimal.ZERO)
        .cacheHit(cacheHit)
        .cacheType(cacheType)
        .latencyMs((int) latency)
        .statusCode(200)
        .build();

    requestLogRepository.save(log);
  }

  private void logError(ApiKey apiKey, ChatCompletionRequest request, Exception error, long latency) {
    RequestLog log = RequestLog.builder()
        .organization(apiKey.getOrganization())
        .apiKey(apiKey)
        .modelRequested(request.getModel())
        .modelUsed(request.getModel())
        .provider("gemini")
        .temperature(request.getTemperature())
        .maxTokens(request.getMaxTokens())
        .inputTokens(0)
        .outputTokens(0)
        .totalTokens(0)
        .cost(BigDecimal.ZERO)
        .cacheHit(false)
        .latencyMs((int) latency)
        .statusCode(500)
        .errorMessage(error.getMessage())
        .build();

    requestLogRepository.save(log);
  }
}
