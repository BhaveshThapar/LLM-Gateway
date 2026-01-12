package io.llmgateway.security;

import io.llmgateway.model.entity.ApiKey;
import io.llmgateway.repository.ApiKeyRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.codec.digest.DigestUtils;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.Optional;

/**
 * Authentication filter that validates API keys from Authorization header
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ApiKeyAuthFilter extends OncePerRequestFilter {

  private final ApiKeyRepository apiKeyRepository;

  @Override
  protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
      FilterChain filterChain) throws ServletException, IOException {

    // Extract API key from Authorization header
    String authHeader = request.getHeader("Authorization");
    if (authHeader == null || !authHeader.startsWith("Bearer ")) {
      response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "Missing or invalid Authorization header");
      return;
    }

    String rawKey = authHeader.substring(7); // Remove "Bearer "
    String keyHash = DigestUtils.sha256Hex(rawKey);

    // Look up API key
    Optional<ApiKey> apiKeyOpt = apiKeyRepository.findByKeyHashAndIsActive(keyHash, true);
    if (apiKeyOpt.isEmpty()) {
      response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "Invalid API key");
      return;
    }

    ApiKey apiKey = apiKeyOpt.get();

    // Check expiration
    if (apiKey.getExpiresAt() != null && apiKey.getExpiresAt().isBefore(LocalDateTime.now())) {
      response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "API key has expired");
      return;
    }

    // Store API key in request attribute for controllers to use
    request.setAttribute("apiKey", apiKey);

    // Continue filter chain
    filterChain.doFilter(request, response);
  }

  @Override
  protected boolean shouldNotFilter(HttpServletRequest request) {
    // Skip filter for health check, metrics, dashboard, etc.
    String path = request.getRequestURI();
    return path.startsWith("/actuator/")
        || path.equals("/health")
        || path.equals("/")
        || path.equals("/index.html");
  }
}
