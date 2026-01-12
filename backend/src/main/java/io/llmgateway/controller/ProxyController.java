package io.llmgateway.controller;

import io.llmgateway.model.dto.ChatCompletionRequest;
import io.llmgateway.model.dto.ChatCompletionResponse;
import io.llmgateway.model.entity.ApiKey;
import io.llmgateway.service.ProxyService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;

/**
 * Main proxy controller - OpenAI-compatible /v1/chat/completions endpoint
 */
@Slf4j
@RestController
@RequestMapping("/v1")
@RequiredArgsConstructor
public class ProxyController {

  private final ProxyService proxyService;

  @PostMapping("/chat/completions")
  public ResponseEntity<ChatCompletionResponse> chatCompletions(
      @RequestBody ChatCompletionRequest request,
      HttpServletRequest httpRequest,
      HttpServletResponse httpResponse) {

    // Get authenticated API key from request attribute (set by ApiKeyAuthFilter)
    ApiKey apiKey = (ApiKey) httpRequest.getAttribute("apiKey");
    if (apiKey == null) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
    }

    try {
      log.info("Processing chat completion request for model: {}", request.getModel());

      var result = proxyService.handleRequest(request, apiKey);

      // Add cache headers
      httpResponse.setHeader("X-Cache-Hit", String.valueOf(result.cacheHit()));
      if (result.cacheType() != null) {
        httpResponse.setHeader("X-Cache-Type", result.cacheType());
      }
      httpResponse.setHeader("X-Provider", "gemini");

      return ResponseEntity.ok(result.response());

    } catch (IOException e) {
      log.error("Error processing request: {}", e.getMessage(), e);
      return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
    }
  }

  @GetMapping("/health")
  public ResponseEntity<String> health() {
    return ResponseEntity.ok("OK");
  }
}
