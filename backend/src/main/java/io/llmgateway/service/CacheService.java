package io.llmgateway.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.llmgateway.model.dto.ChatCompletionRequest;
import io.llmgateway.model.dto.ChatCompletionResponse;
import io.llmgateway.model.entity.ApiKey;
import io.llmgateway.model.entity.CachedResponse;
import io.llmgateway.repository.CachedResponseRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.TimeUnit;

/**
 * Intelligent caching service with 3-tier lookup:
 * 1. Redis exact match (< 1ms)
 * 2. PostgreSQL semantic similarity (~5-10ms)
 * 3. Cache miss - call LLM
 */
@Slf4j
@Service
public class CacheService {

  private final CachedResponseRepository cachedResponseRepository;
  private final EmbeddingService embeddingService;
  private final RedisTemplate<String, Object> redisTemplate;
  private final ObjectMapper objectMapper;

  private final int exactMatchTtl;
  private final int semanticTtl;
  private final double similarityThreshold;
  private final double temperatureThreshold;

  private static final String REDIS_CACHE_PREFIX = "cache:";

  public CacheService(
      CachedResponseRepository cachedResponseRepository,
      EmbeddingService embeddingService,
      RedisTemplate<String, Object> redisTemplate,
      ObjectMapper objectMapper,
      @Value("${llm-gateway.cache.exact-match-ttl:3600}") int exactMatchTtl,
      @Value("${llm-gateway.cache.semantic-ttl:86400}") int semanticTtl,
      @Value("${llm-gateway.cache.similarity-threshold:0.95}") double similarityThreshold,
      @Value("${llm-gateway.cache.temperature-threshold:0.3}") double temperatureThreshold) {
    this.cachedResponseRepository = cachedResponseRepository;
    this.embeddingService = embeddingService;
    this.redisTemplate = redisTemplate;
    this.objectMapper = objectMapper;
    this.exactMatchTtl = exactMatchTtl;
    this.semanticTtl = semanticTtl;
    this.similarityThreshold = similarityThreshold;
    this.temperatureThreshold = temperatureThreshold;
  }

  /**
   * Check cache for a matching response
   * Returns Optional with response and cache type (exact/semantic)
   */
  public Optional<CacheHit> checkCache(ChatCompletionRequest request, ApiKey apiKey) {
    if (!isCacheable(request)) {
      log.debug("Request not cacheable due to high temperature: {}", request.getTemperature());
      return Optional.empty();
    }

    try {
      // Generate cache key
      String cacheKey = generateCacheKey(request);
      Long orgId = apiKey.getOrganization().getId();

      // Tier 1: Check Redis for exact match
      String redisKey = REDIS_CACHE_PREFIX + cacheKey;
      Object cached = redisTemplate.opsForValue().get(redisKey);
      if (cached != null) {
        log.info("Cache HIT (exact match) from Redis for key: {}", cacheKey);
        @SuppressWarnings("unchecked")
        Map<String, Object> responseMap = (Map<String, Object>) cached;
        ChatCompletionResponse response = objectMapper.convertValue(responseMap, ChatCompletionResponse.class);
        return Optional.of(new CacheHit(response, "exact"));
      }

      // Tier 2: Check PostgreSQL for semantic match
      float[] embedding = embeddingService.generateEmbedding(request.getMessages());
      String embeddingStr = embeddingService.embeddingToString(embedding);

      Optional<CachedResponse> semanticMatch = cachedResponseRepository.findBySimilarity(
          orgId,
          request.getModel(),
          request.getTemperature() != null ? request.getTemperature() : 0.0,
          embeddingStr,
          similarityThreshold);

      if (semanticMatch.isPresent()) {
        log.info("Cache HIT (semantic match) from PostgreSQL for key: {}", cacheKey);
        CachedResponse cachedResponse = semanticMatch.get();

        // Update access count
        cachedResponseRepository.incrementAccessCount(cachedResponse.getId(), LocalDateTime.now());

        // Cache in Redis for next time
        redisTemplate.opsForValue().set(redisKey, cachedResponse.getResponseJson(), exactMatchTtl, TimeUnit.SECONDS);

        ChatCompletionResponse response = objectMapper.convertValue(
            cachedResponse.getResponseJson(),
            ChatCompletionResponse.class);
        return Optional.of(new CacheHit(response, "semantic"));
      }

      log.debug("Cache MISS for key: {}", cacheKey);
      return Optional.empty();

    } catch (Exception e) {
      log.error("Error checking cache", e);
      return Optional.empty(); // On error, proceed without cache
    }
  }

  /**
   * Store response in both Redis and PostgreSQL
   */
  @Transactional
  public void cacheResponse(ChatCompletionRequest request, ChatCompletionResponse response, ApiKey apiKey) {
    if (!isCacheable(request)) {
      return;
    }

    try {
      String cacheKey = generateCacheKey(request);

      // Generate embedding
      float[] embedding = embeddingService.generateEmbedding(request.getMessages());
      String embeddingStr = embeddingService.embeddingToString(embedding);

      // Store in Redis
      String redisKey = REDIS_CACHE_PREFIX + cacheKey;
      Map<String, Object> responseMap = objectMapper.convertValue(response, Map.class);
      redisTemplate.opsForValue().set(redisKey, responseMap, exactMatchTtl, TimeUnit.SECONDS);

      // Store in PostgreSQL
      Map<String, Object> requestMap = new HashMap<>();
      requestMap.put("model", request.getModel());
      requestMap.put("messages", request.getMessages());
      requestMap.put("temperature", request.getTemperature());

      int tokenCount = response.getUsage() != null ? response.getUsage().getTotalTokens() : 0;

      CachedResponse cachedResponse = CachedResponse.builder()
          .organization(apiKey.getOrganization())
          .cacheKey(cacheKey)
          .embedding(embeddingStr)
          .model(request.getModel())
          .temperature(request.getTemperature() != null ? request.getTemperature() : 0.0)
          .requestJson(requestMap)
          .responseJson(responseMap)
          .tokenCount(tokenCount)
          .expiresAt(LocalDateTime.now().plusSeconds(semanticTtl))
          .build();

      cachedResponseRepository.save(cachedResponse);
      log.info("Cached response for key: {}", cacheKey);

    } catch (Exception e) {
      log.error("Error caching response", e);
      // Don't throw - caching failure shouldn't break the request
    }
  }

  /**
   * Check if request is cacheable based on temperature
   */
  private boolean isCacheable(ChatCompletionRequest request) {
    Double temp = request.getTemperature();
    return temp == null || temp <= temperatureThreshold;
  }

  /**
   * Generate SHA-256 cache key from request
   */
  private String generateCacheKey(ChatCompletionRequest request) {
    try {
      String content = request.getModel() +
          "|" + request.getMessages() +
          "|" + (request.getTemperature() != null ? request.getTemperature() : "0.0");

      MessageDigest digest = MessageDigest.getInstance("SHA-256");
      byte[] hash = digest.digest(content.getBytes(StandardCharsets.UTF_8));

      StringBuilder hexString = new StringBuilder();
      for (byte b : hash) {
        String hex = Integer.toHexString(0xff & b);
        if (hex.length() == 1)
          hexString.append('0');
        hexString.append(hex);
      }
      return hexString.toString();
    } catch (NoSuchAlgorithmException e) {
      throw new RuntimeException("SHA-256 algorithm not found", e);
    }
  }

  /**
   * Cache hit result with response and cache type
   */
  public record CacheHit(ChatCompletionResponse response, String cacheType) {
  }
}
