package io.llmgateway.repository;

import io.llmgateway.model.entity.CachedResponse;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Optional;

@Repository
public interface CachedResponseRepository extends JpaRepository<CachedResponse, Long> {

  /**
   * Find exact cache match by key and organization
   */
  Optional<CachedResponse> findByCacheKeyAndOrganizationIdAndExpiresAtAfter(
      String cacheKey,
      Long organizationId,
      LocalDateTime now);

  /**
   * Find semantically similar cached response using vector similarity
   * Uses cosine distance: 1 - (embedding <=> query_embedding)
   * Returns the closest match above the similarity threshold
   */
  @Query(value = """
      SELECT * FROM cached_responses
      WHERE organization_id = ?1
      AND model = ?2
      AND temperature <= ?3
      AND 1 - (embedding <=> CAST(?4 AS vector)) > ?5
      AND expires_at > NOW()
      ORDER BY embedding <=> CAST(?4 AS vector)
      LIMIT 1
      """, nativeQuery = true)
  Optional<CachedResponse> findBySimilarity(
      Long organizationId,
      String model,
      Double maxTemperature,
      String queryEmbedding, // Format: '[0.1,0.2,...]'
      Double similarityThreshold);

  /**
   * Update access count and last accessed time
   */
  @Modifying
  @Query("UPDATE CachedResponse c SET c.accessCount = c.accessCount + 1, c.lastAccessedAt = ?2 WHERE c.id = ?1")
  void incrementAccessCount(Long id, LocalDateTime accessedAt);

  /**
   * Delete expired cache entries
   */
  @Modifying
  @Query("DELETE FROM CachedResponse c WHERE c.expiresAt < ?1")
  int deleteExpired(LocalDateTime now);
}
