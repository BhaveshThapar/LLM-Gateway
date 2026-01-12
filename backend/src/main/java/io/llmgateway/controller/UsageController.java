package io.llmgateway.controller;

import io.llmgateway.model.dto.*;
import io.llmgateway.model.entity.ApiKey;
import io.llmgateway.repository.RequestLogRepository;
import io.llmgateway.service.AnalyticsService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

/**
 * Analytics and usage tracking endpoints
 */
@Slf4j
@RestController
@RequiredArgsConstructor
public class UsageController {

  private final RequestLogRepository requestLogRepository;
  private final AnalyticsService analyticsService;

  @GetMapping("/v1/usage")
  public ResponseEntity<Map<String, Object>> getUsage(
      @RequestParam(required = false, defaultValue = "7") int days,
      HttpServletRequest httpRequest) {

    ApiKey apiKey = (ApiKey) httpRequest.getAttribute("apiKey");
    if (apiKey == null) {
      return ResponseEntity.status(401).build();
    }

    Long orgId = apiKey.getOrganization().getId();
    LocalDateTime startDate = LocalDateTime.now().minusDays(days);

    // Get statistics
    BigDecimal totalCost = requestLogRepository.getTotalCost(orgId, startDate);
    Long cacheHits = requestLogRepository.getCacheHitCount(orgId, startDate);
    Long totalRequests = requestLogRepository.getTotalRequests(orgId, startDate);
    Double avgCachedLatency = requestLogRepository.getAvgCachedLatency(orgId);
    Double avgNonCachedLatency = requestLogRepository.getAvgNonCachedLatency(orgId);

    // Calculate cache hit rate
    double cacheHitRate = totalRequests > 0 ? (cacheHits.doubleValue() / totalRequests.doubleValue()) * 100 : 0;

    Map<String, Object> response = new HashMap<>();
    response.put("period_days", days);
    response.put("total_requests", totalRequests);
    response.put("total_cost", totalCost != null ? totalCost : BigDecimal.ZERO);
    response.put("cache_hit_rate", String.format("%.2f%%", cacheHitRate));
    response.put("cache_hits", cacheHits);
    response.put("avg_cached_latency_ms", avgCachedLatency != null ? avgCachedLatency.intValue() : 0);
    response.put("avg_non_cached_latency_ms", avgNonCachedLatency != null ? avgNonCachedLatency.intValue() : 0);

    return ResponseEntity.ok(response);
  }

  @GetMapping("/v1/analytics/usage")
  public ResponseEntity<UsageStats> getUsageStats(
      @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
      @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
      HttpServletRequest httpRequest) {

    ApiKey apiKey = (ApiKey) httpRequest.getAttribute("apiKey");
    if (apiKey == null) {
      return ResponseEntity.status(401).build();
    }

    UsageStats stats = analyticsService.getUsageStats(apiKey.getOrganization().getId(), startDate, endDate);
    return ResponseEntity.ok(stats);
  }

  @GetMapping("/v1/analytics/costs")
  public ResponseEntity<CostBreakdown> getCostBreakdown(
      @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
      @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
      HttpServletRequest httpRequest) {

    ApiKey apiKey = (ApiKey) httpRequest.getAttribute("apiKey");
    if (apiKey == null) {
      return ResponseEntity.status(401).build();
    }

    CostBreakdown breakdown = analyticsService.getCostBreakdown(apiKey.getOrganization().getId(), startDate, endDate);
    return ResponseEntity.ok(breakdown);
  }

  @GetMapping("/v1/analytics/cache")
  public ResponseEntity<CacheMetrics> getCacheMetrics(
      @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
      @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
      HttpServletRequest httpRequest) {

    ApiKey apiKey = (ApiKey) httpRequest.getAttribute("apiKey");
    if (apiKey == null) {
      return ResponseEntity.status(401).build();
    }

    CacheMetrics metrics = analyticsService.getCacheMetrics(apiKey.getOrganization().getId(), startDate, endDate);
    return ResponseEntity.ok(metrics);
  }

  @GetMapping("/v1/analytics/budget")
  public ResponseEntity<BudgetStatus> getBudgetStatus(HttpServletRequest httpRequest) {

    ApiKey apiKey = (ApiKey) httpRequest.getAttribute("apiKey");
    if (apiKey == null) {
      return ResponseEntity.status(401).build();
    }

    BudgetStatus status = analyticsService.getBudgetStatus(apiKey);
    return ResponseEntity.ok(status);
  }
}
