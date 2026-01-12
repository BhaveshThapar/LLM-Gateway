package io.llmgateway.repository;

import io.llmgateway.model.entity.ApiKey;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Optional;

@Repository
public interface ApiKeyRepository extends JpaRepository<ApiKey, Long> {

  Optional<ApiKey> findByKeyHashAndIsActive(String keyHash, Boolean isActive);

  @Modifying
  @Query("UPDATE ApiKey a SET a.lastUsedAt = :timestamp WHERE a.id = :id")
  void updateLastUsedAt(Long id, LocalDateTime timestamp);
}
