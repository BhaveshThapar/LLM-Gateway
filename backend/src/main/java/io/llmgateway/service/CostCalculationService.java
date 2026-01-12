package io.llmgateway.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Service for calculating LLM API costs based on token usage and model pricing
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CostCalculationService {

  private final JdbcTemplate jdbcTemplate;

  public BigDecimal calculateCost(String provider, String model, int inputTokens, int outputTokens) {
    // Query latest pricing for provider/model
    String sql = "SELECT input_price_per_1m_tokens, output_price_per_1m_tokens " +
        "FROM model_pricing " +
        "WHERE provider = ? AND model = ? " +
        "ORDER BY effective_date DESC LIMIT 1";

    try {
      return jdbcTemplate.queryForObject(sql, (rs, rowNum) -> {
        BigDecimal inputPrice = rs.getBigDecimal("input_price_per_1m_tokens");
        BigDecimal outputPrice = rs.getBigDecimal("output_price_per_1m_tokens");

        // Calculate cost: (tokens / 1,000,000) * price_per_million
        BigDecimal inputCost = BigDecimal.valueOf(inputTokens)
            .multiply(inputPrice)
            .divide(BigDecimal.valueOf(1_000_000), 6, RoundingMode.HALF_UP);

        BigDecimal outputCost = BigDecimal.valueOf(outputTokens)
            .multiply(outputPrice)
            .divide(BigDecimal.valueOf(1_000_000), 6, RoundingMode.HALF_UP);

        return inputCost.add(outputCost);
      }, provider, model);

    } catch (Exception e) {
      log.error("Error calculating cost for {}/{}: {}", provider, model, e.getMessage());
      // Return zero cost if pricing not found
      return BigDecimal.ZERO;
    }
  }
}
