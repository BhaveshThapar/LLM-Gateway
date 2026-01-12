package io.llmgateway.model.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;

/**
 * Cost breakdown DTO for analytics
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CostBreakdown {

  private UsageStats.Period period;
  private BigDecimal totalCost;
  private BigDecimal costSaved;
  private Map<String, BigDecimal> byModel;
  private Map<String, BigDecimal> byProvider;
  private Map<LocalDate, DailyCost> byDay;

  @Data
  @Builder
  @NoArgsConstructor
  @AllArgsConstructor
  public static class DailyCost {
    private LocalDate date;
    private BigDecimal cost;
    private BigDecimal saved;
  }
}
