package io.llmgateway.model.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

/**
 * Budget status DTO for tracking spend
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BudgetStatus {

  private BigDecimal monthlyBudget;
  private BigDecimal currentSpend;
  private BigDecimal remaining;
  private Double percentUsed;
  private BigDecimal projectedMonthly;
  private List<BudgetAlert> alerts;

  @Data
  @Builder
  @NoArgsConstructor
  @AllArgsConstructor
  public static class BudgetAlert {
    private String level; // info, warning, danger
    private String message;
  }
}
