package io.llmgateway.service;

import io.llmgateway.model.dto.*;
import io.llmgateway.model.entity.ApiKey;
import io.llmgateway.model.entity.RequestLog;
import io.llmgateway.repository.RequestLogRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Analytics service for usage stats, cost breakdown, cache metrics, and budget
 * tracking
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AnalyticsService {

  private final RequestLogRepository requestLogRepository;

  /**
   * Get usage statistics for a date range
   */
  public UsageStats getUsageStats(Long orgId, LocalDate startDate, LocalDate endDate) {
    LocalDateTime start = startDate.atStartOfDay();
    LocalDateTime end = endDate.plusDays(1).atStartOfDay();

    List<RequestLog> logs = requestLogRepository.findByOrganizationIdAndCreatedAtBetween(orgId, start, end);

    // Total stats
    long totalRequests = logs.size();
    long totalTokens = logs.stream()
        .mapToLong(RequestLog::getTotalTokens)
        .sum();

    // By model
    Map<String, UsageStats.ModelUsage> byModel = logs.stream()
        .collect(Collectors.groupingBy(
            RequestLog::getModelUsed,
            Collectors.collectingAndThen(
                Collectors.toList(),
                list -> UsageStats.ModelUsage.builder()
                    .requests((long) list.size())
                    .tokens(list.stream().mapToLong(RequestLog::getTotalTokens).sum())
                    .build())));

    // By day
    Map<LocalDate, UsageStats.DailyUsage> byDay = logs.stream()
        .collect(Collectors.groupingBy(
            log -> log.getCreatedAt().toLocalDate(),
            Collectors.collectingAndThen(
                Collectors.toList(),
                list -> UsageStats.DailyUsage.builder()
                    .date(list.get(0).getCreatedAt().toLocalDate())
                    .requests((long) list.size())
                    .tokens(list.stream().mapToLong(RequestLog::getTotalTokens).sum())
                    .build())));

    return UsageStats.builder()
        .period(UsageStats.Period.builder()
            .startDate(startDate)
            .endDate(endDate)
            .build())
        .totalRequests(totalRequests)
        .totalTokens(totalTokens)
        .byModel(byModel)
        .byDay(byDay)
        .build();
  }

  /**
   * Get cost breakdown for a date range
   */
  public CostBreakdown getCostBreakdown(Long orgId, LocalDate startDate, LocalDate endDate) {
    LocalDateTime start = startDate.atStartOfDay();
    LocalDateTime end = endDate.plusDays(1).atStartOfDay();

    List<RequestLog> logs = requestLogRepository.findByOrganizationIdAndCreatedAtBetween(orgId, start, end);

    // Total cost and savings
    BigDecimal totalCost = logs.stream()
        .map(RequestLog::getCost)
        .filter(Objects::nonNull)
        .reduce(BigDecimal.ZERO, BigDecimal::add);

    BigDecimal costSaved = logs.stream()
        .map(RequestLog::getCostSaved)
        .filter(Objects::nonNull)
        .reduce(BigDecimal.ZERO, BigDecimal::add);

    // By model
    Map<String, BigDecimal> byModel = logs.stream()
        .collect(Collectors.groupingBy(
            RequestLog::getModelUsed,
            Collectors.reducing(
                BigDecimal.ZERO,
                log -> log.getCost() != null ? log.getCost() : BigDecimal.ZERO,
                BigDecimal::add)));

    // By provider
    Map<String, BigDecimal> byProvider = logs.stream()
        .collect(Collectors.groupingBy(
            RequestLog::getProvider,
            Collectors.reducing(
                BigDecimal.ZERO,
                log -> log.getCost() != null ? log.getCost() : BigDecimal.ZERO,
                BigDecimal::add)));

    // By day
    Map<LocalDate, CostBreakdown.DailyCost> byDay = logs.stream()
        .collect(Collectors.groupingBy(
            log -> log.getCreatedAt().toLocalDate(),
            Collectors.collectingAndThen(
                Collectors.toList(),
                list -> CostBreakdown.DailyCost.builder()
                    .date(list.get(0).getCreatedAt().toLocalDate())
                    .cost(list.stream()
                        .map(RequestLog::getCost)
                        .filter(Objects::nonNull)
                        .reduce(BigDecimal.ZERO, BigDecimal::add))
                    .saved(list.stream()
                        .map(RequestLog::getCostSaved)
                        .filter(Objects::nonNull)
                        .reduce(BigDecimal.ZERO, BigDecimal::add))
                    .build())));

    return CostBreakdown.builder()
        .period(UsageStats.Period.builder()
            .startDate(startDate)
            .endDate(endDate)
            .build())
        .totalCost(totalCost)
        .costSaved(costSaved)
        .byModel(byModel)
        .byProvider(byProvider)
        .byDay(byDay)
        .build();
  }

  /**
   * Get cache performance metrics
   */
  public CacheMetrics getCacheMetrics(Long orgId, LocalDate startDate, LocalDate endDate) {
    LocalDateTime start = startDate.atStartOfDay();
    LocalDateTime end = endDate.plusDays(1).atStartOfDay();

    List<RequestLog> logs = requestLogRepository.findByOrganizationIdAndCreatedAtBetween(orgId, start, end);

    long totalHits = logs.stream().filter(RequestLog::getCacheHit).count();
    long totalMisses = logs.stream().filter(log -> !log.getCacheHit()).count();
    long totalRequests = logs.size();

    double hitRate = totalRequests > 0 ? (totalHits * 100.0 / totalRequests) : 0.0;

    // By cache type
    Map<String, Long> byType = logs.stream()
        .filter(RequestLog::getCacheHit)
        .filter(log -> log.getCacheType() != null)
        .collect(Collectors.groupingBy(
            RequestLog::getCacheType,
            Collectors.counting()));

    // Average latencies
    Double avgCachedLatency = logs.stream()
        .filter(RequestLog::getCacheHit)
        .mapToInt(RequestLog::getLatencyMs)
        .average()
        .orElse(0.0);

    Double avgNonCachedLatency = logs.stream()
        .filter(log -> !log.getCacheHit())
        .mapToInt(RequestLog::getLatencyMs)
        .average()
        .orElse(0.0);

    // Cost saved
    BigDecimal costSaved = logs.stream()
        .filter(RequestLog::getCacheHit)
        .map(RequestLog::getCostSaved)
        .filter(Objects::nonNull)
        .reduce(BigDecimal.ZERO, BigDecimal::add);

    return CacheMetrics.builder()
        .period(UsageStats.Period.builder()
            .startDate(startDate)
            .endDate(endDate)
            .build())
        .hitRate(Math.round(hitRate * 100.0) / 100.0) // Round to 2 decimals
        .totalHits(totalHits)
        .totalMisses(totalMisses)
        .byType(byType)
        .avgCachedLatency(Math.round(avgCachedLatency * 100.0) / 100.0)
        .avgNonCachedLatency(Math.round(avgNonCachedLatency * 100.0) / 100.0)
        .costSaved(costSaved)
        .build();
  }

  /**
   * Get budget status for current month
   */
  public BudgetStatus getBudgetStatus(ApiKey apiKey) {
    Long orgId = apiKey.getOrganization().getId();
    BigDecimal monthlyBudget = apiKey.getOrganization().getMonthlyBudget();

    // Get current month's spend
    LocalDate monthStart = LocalDate.now().withDayOfMonth(1);
    LocalDate monthEnd = LocalDate.now();
    LocalDateTime start = monthStart.atStartOfDay();
    LocalDateTime end = monthEnd.plusDays(1).atStartOfDay();

    List<RequestLog> logs = requestLogRepository.findByOrganizationIdAndCreatedAtBetween(orgId, start, end);

    BigDecimal currentSpend = logs.stream()
        .map(RequestLog::getCost)
        .filter(Objects::nonNull)
        .reduce(BigDecimal.ZERO, BigDecimal::add);

    BigDecimal remaining = monthlyBudget != null ? monthlyBudget.subtract(currentSpend) : BigDecimal.ZERO;

    double percentUsed = monthlyBudget != null && monthlyBudget.compareTo(BigDecimal.ZERO) > 0
        ? currentSpend.divide(monthlyBudget, 4, RoundingMode.HALF_UP).multiply(BigDecimal.valueOf(100)).doubleValue()
        : 0.0;

    // Project monthly spend
    long daysInMonth = monthStart.lengthOfMonth();
    long daysPassed = ChronoUnit.DAYS.between(monthStart, monthEnd) + 1;
    BigDecimal projectedMonthly = daysPassed > 0
        ? currentSpend.multiply(BigDecimal.valueOf(daysInMonth)).divide(BigDecimal.valueOf(daysPassed), 2,
            RoundingMode.HALF_UP)
        : BigDecimal.ZERO;

    // Generate alerts
    List<BudgetStatus.BudgetAlert> alerts = new ArrayList<>();
    if (percentUsed >= 100) {
      alerts.add(BudgetStatus.BudgetAlert.builder()
          .level("danger")
          .message("Budget exceeded! " + percentUsed + "% of monthly budget used")
          .build());
    } else if (percentUsed >= 80) {
      alerts.add(BudgetStatus.BudgetAlert.builder()
          .level("warning")
          .message("Approaching budget limit - " + String.format("%.2f", percentUsed) + "% used")
          .build());
    } else {
      alerts.add(BudgetStatus.BudgetAlert.builder()
          .level("info")
          .message("On track - " + String.format("%.2f", percentUsed) + "% of monthly budget used")
          .build());
    }

    return BudgetStatus.builder()
        .monthlyBudget(monthlyBudget)
        .currentSpend(currentSpend.setScale(6, RoundingMode.HALF_UP))
        .remaining(remaining.setScale(6, RoundingMode.HALF_UP))
        .percentUsed(Math.round(percentUsed * 100.0) / 100.0)
        .projectedMonthly(projectedMonthly)
        .alerts(alerts)
        .build();
  }
}
