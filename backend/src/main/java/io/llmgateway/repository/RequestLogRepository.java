package io.llmgateway.repository;

import io.llmgateway.model.entity.RequestLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface RequestLogRepository extends JpaRepository<RequestLog, Long> {

  @Query("SELECT SUM(r.cost) FROM RequestLog r WHERE r.organization.id = :orgId AND r.createdAt >= :startDate")
  BigDecimal getTotalCost(Long orgId, LocalDateTime startDate);

  @Query("SELECT COUNT(r) FROM RequestLog r WHERE r.organization.id = :orgId AND r.cacheHit = true AND r.createdAt >= :startDate")
  Long getCacheHitCount(Long orgId, LocalDateTime startDate);

  @Query("SELECT COUNT(r) FROM RequestLog r WHERE r.organization.id = :orgId AND r.createdAt >= :startDate")
  Long getTotalRequests(Long orgId, LocalDateTime startDate);

  @Query("SELECT AVG(r.latencyMs) FROM RequestLog r WHERE r.organization.id = :orgId AND r.cacheHit = true")
  Double getAvgCachedLatency(Long orgId);

  @Query("SELECT AVG(r.latencyMs) FROM RequestLog r WHERE r.organization.id = :orgId AND r.cacheHit = false")
  Double getAvgNonCachedLatency(Long orgId);

  List<RequestLog> findByOrganizationIdOrderByCreatedAtDesc(Long orgId);

  // Analytics queries with date range
  List<RequestLog> findByOrganizationIdAndCreatedAtBetween(
      Long orgId,
      LocalDateTime startDate,
      LocalDateTime endDate);

  @Query("SELECT SUM(r.costSaved) FROM RequestLog r WHERE r.organization.id = :orgId AND r.createdAt BETWEEN :startDate AND :endDate")
  BigDecimal getTotalCostSaved(Long orgId, LocalDateTime startDate, LocalDateTime endDate);
}
