package io.llmgateway.model.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;
import java.util.Map;

@Entity
@Table(name = "cached_responses")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CachedResponse {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "organization_id", nullable = false)
  private Organization organization;

  @Column(name = "cache_key", nullable = false, length = 64)
  private String cacheKey;

  @Column(name = "embedding", nullable = false, columnDefinition = "vector(768)")
  private String embedding; // Stored as string, will be vector in DB

  @Column(nullable = false, length = 100)
  private String model;

  @Column(nullable = false)
  private Double temperature;

  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "request_json", nullable = false, columnDefinition = "jsonb")
  private Map<String, Object> requestJson;

  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "response_json", nullable = false, columnDefinition = "jsonb")
  private Map<String, Object> responseJson;

  @Column(name = "token_count", nullable = false)
  private Integer tokenCount;

  @Column(name = "created_at", nullable = false, updatable = false)
  private LocalDateTime createdAt;

  @Column(name = "expires_at", nullable = false)
  private LocalDateTime expiresAt;

  @Column(name = "access_count")
  @Builder.Default
  private Integer accessCount = 0;

  @Column(name = "last_accessed_at")
  private LocalDateTime lastAccessedAt;

  @PrePersist
  protected void onCreate() {
    createdAt = LocalDateTime.now();
  }
}
