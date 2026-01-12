package io.llmgateway.model.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.Map;

/**
 * Cache performance metrics DTO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CacheMetrics {

  private UsageStats.Period period;
  private Double hitRate; // Percentage
  private Long totalHits;
  private Long totalMisses;
  private Map<String, Long> byType; // exact, semantic
  private Double avgCachedLatency; // milliseconds
  private Double avgNonCachedLatency;
  private BigDecimal costSaved;
}
