package io.llmgateway.provider;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.llmgateway.model.dto.ChatCompletionRequest;
import io.llmgateway.model.dto.ChatCompletionResponse;
import io.llmgateway.model.dto.Message;
import lombok.extern.slf4j.Slf4j;
import okhttp3.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.time.Instant;
import java.util.*;

/**
 * Gemini API adapter - converts OpenAI format to Gemini format
 * Supports Gemini 1.5 Flash and Pro with free tier handling
 */
@Slf4j
@Component
public class GeminiAdapter {

  private final OkHttpClient httpClient;
  private final ObjectMapper objectMapper;
  private final String apiKey;
  private final String endpoint;

  public GeminiAdapter(
      @Value("${llm-gateway.providers.gemini.api-key}") String apiKey,
      @Value("${llm-gateway.providers.gemini.endpoint}") String endpoint) {
    this.apiKey = apiKey;
    this.endpoint = endpoint;
    this.httpClient = new OkHttpClient.Builder()
        .connectTimeout(30, java.util.concurrent.TimeUnit.SECONDS)
        .readTimeout(60, java.util.concurrent.TimeUnit.SECONDS)
        .build();
    this.objectMapper = new ObjectMapper();
  }

  public ChatCompletionResponse execute(ChatCompletionRequest request) throws IOException {
    long startTime = System.currentTimeMillis();

    // Convert OpenAI format to Gemini format
    Map<String, Object> geminiRequest = buildGeminiRequest(request);

    // Map model names to current Gemini versions
    String modelName = mapModelName(request.getModel());

    // Build API URL
    String modelPath = modelName.startsWith("models/")
        ? modelName
        : "models/" + modelName;
    String url = endpoint + "/" + modelPath + ":generateContent?key=" + apiKey;

    // Make HTTP request
    RequestBody body = RequestBody.create(
        objectMapper.writeValueAsString(geminiRequest),
        MediaType.parse("application/json"));

    Request httpRequest = new Request.Builder()
        .url(url)
        .post(body)
        .addHeader("Content-Type", "application/json")
        .build();

    try (Response response = httpClient.newCall(httpRequest).execute()) {
      if (!response.isSuccessful()) {
        String errorBody = response.body() != null ? response.body().string() : "Unknown error";
        log.error("Gemini API error: {} - {}", response.code(), errorBody);
        throw new IOException("Gemini API error: " + response.code() + " - " + errorBody);
      }

      String responseBody = response.body().string();
      JsonNode geminiResponse = objectMapper.readTree(responseBody);

      // Convert Gemini response back to OpenAI format
      return convertToOpenAIResponse(geminiResponse, request.getModel(), startTime);
    }
  }

  /**
   * Map legacy/common model names to current Gemini model versions
   */
  private String mapModelName(String requestedModel) {
    return switch (requestedModel) {
      case "gemini-1.5-flash", "gemini-flash" -> "gemini-2.5-flash";
      case "gemini-1.5-pro", "gemini-pro" -> "gemini-2.5-pro";
      case "gemini-2.0-flash-exp" -> "gemini-2.0-flash-exp";
      default -> requestedModel; // Use as-is if already correct
    };
  }

  private Map<String, Object> buildGeminiRequest(ChatCompletionRequest request) {
    Map<String, Object> geminiRequest = new HashMap<>();

    // Convert messages to Gemini contents
    List<Map<String, Object>> contents = new ArrayList<>();

    // Gemini uses "user" and "model" roles (not "system" or "assistant")
    // Combine system message with first user message if present
    StringBuilder systemPrompt = new StringBuilder();
    for (Message msg : request.getMessages()) {
      if ("system".equals(msg.getRole())) {
        systemPrompt.append(msg.getContent()).append("\n\n");
      }
    }

    for (Message msg : request.getMessages()) {
      if ("system".equals(msg.getRole())) {
        continue; // Already handled
      }

      Map<String, Object> content = new HashMap<>();
      String role = "assistant".equals(msg.getRole()) ? "model" : "user";
      content.put("role", role);

      Map<String, Object> part = new HashMap<>();
      String text = msg.getContent();
      if (role.equals("user") && systemPrompt.length() > 0) {
        text = systemPrompt.toString() + text;
        systemPrompt.setLength(0); // Only prepend once
      }
      part.put("text", text);
      content.put("parts", Collections.singletonList(part));

      contents.add(content);
    }

    geminiRequest.put("contents", contents);

    // Generation config
    Map<String, Object> generationConfig = new HashMap<>();
    if (request.getTemperature() != null) {
      generationConfig.put("temperature", request.getTemperature());
    }
    if (request.getMaxTokens() != null) {
      generationConfig.put("maxOutputTokens", request.getMaxTokens());
    }
    if (request.getTopP() != null) {
      generationConfig.put("topP", request.getTopP());
    }
    if (!generationConfig.isEmpty()) {
      geminiRequest.put("generationConfig", generationConfig);
    }

    return geminiRequest;
  }

  private ChatCompletionResponse convertToOpenAIResponse(JsonNode geminiResponse, String model, long startTime) {
    // Extract generated text
    String text = geminiResponse
        .path("candidates")
        .get(0)
        .path("content")
        .path("parts")
        .get(0)
        .path("text")
        .asText();

    // Extract token usage
    JsonNode usageMetadata = geminiResponse.path("usageMetadata");
    int promptTokens = usageMetadata.path("promptTokenCount").asInt(0);
    int completionTokens = usageMetadata.path("candidatesTokenCount").asInt(0);
    int totalTokens = usageMetadata.path("totalTokenCount").asInt(0);

    // Build OpenAI-compatible response
    return ChatCompletionResponse.builder()
        .id("chatcmpl-" + UUID.randomUUID().toString())
        .object("chat.completion")
        .created(Instant.now().getEpochSecond())
        .model(model)
        .choices(Collections.singletonList(
            ChatCompletionResponse.Choice.builder()
                .index(0)
                .message(Message.builder()
                    .role("assistant")
                    .content(text)
                    .build())
                .finishReason("stop")
                .build()))
        .usage(ChatCompletionResponse.Usage.builder()
            .promptTokens(promptTokens)
            .completionTokens(completionTokens)
            .totalTokens(totalTokens)
            .build())
        .build();
  }
}
