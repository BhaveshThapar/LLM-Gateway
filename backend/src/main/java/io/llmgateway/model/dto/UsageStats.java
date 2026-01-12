package io.llmgateway.model.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.Map;

/**
 * Usage statistics DTO for analytics
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UsageStats {

  private Period period;
  private Long totalRequests;
  private Long totalTokens;
  private Map<String, ModelUsage> byModel;
  private Map<LocalDate, DailyUsage> byDay;

  @Data
  @Builder
  @NoArgsConstructor
  @AllArgsConstructor
  public static class Period {
    private LocalDate startDate;
    private LocalDate endDate;
  }

  @Data
  @Builder
  @NoArgsConstructor
  @AllArgsConstructor
  public static class ModelUsage {
    private Long requests;
    private Long tokens;
  }

  @Data
  @Builder
  @NoArgsConstructor
  @AllArgsConstructor
  public static class DailyUsage {
    private LocalDate date;
    private Long requests;
    private Long tokens;
  }
}
