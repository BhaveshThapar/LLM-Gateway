package io.llmgateway.model.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;

@Entity
@Table(name = "request_logs", indexes = {
    @Index(name = "idx_org_created", columnList = "organization_id,created_at"),
    @Index(name = "idx_cost", columnList = "cost")
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RequestLog {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "organization_id", nullable = false)
  private Organization organization;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "api_key_id", nullable = false)
  private ApiKey apiKey;

  @Column(name = "model_requested", nullable = false)
  private String modelRequested;

  @Column(name = "model_used", nullable = false)
  private String modelUsed;

  @Column(nullable = false)
  private String provider;

  private Double temperature;

  @Column(name = "max_tokens")
  private Integer maxTokens;

  @Column(name = "input_tokens", nullable = false)
  private Integer inputTokens;

  @Column(name = "output_tokens", nullable = false)
  private Integer outputTokens;

  @Column(name = "total_tokens", nullable = false)
  private Integer totalTokens;

  @Column(precision = 10, scale = 6, nullable = false)
  private BigDecimal cost;

  @Column(name = "cost_saved", precision = 10, scale = 6)
  @Builder.Default
  private BigDecimal costSaved = BigDecimal.ZERO;

  @Column(name = "cache_hit", nullable = false)
  @Builder.Default
  private Boolean cacheHit = false;

  @Column(name = "cache_type")
  private String cacheType; // exact, semantic

  @Column(name = "similarity_score")
  private Double similarityScore;

  @Column(name = "latency_ms", nullable = false)
  private Integer latencyMs;

  @Column(name = "ttft_ms")
  private Integer ttftMs; // Time to first token

  @Column(name = "status_code", nullable = false)
  private Integer statusCode;

  @Column(name = "error_message", columnDefinition = "TEXT")
  private String errorMessage;

  @JdbcTypeCode(SqlTypes.JSON)
  @Column(columnDefinition = "jsonb")
  private Map<String, String> tags;

  @Column(name = "created_at", nullable = false, updatable = false)
  private LocalDateTime createdAt;

  @PrePersist
  protected void onCreate() {
    createdAt = LocalDateTime.now();
  }
}
