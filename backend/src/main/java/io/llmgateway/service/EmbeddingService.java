package io.llmgateway.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.llmgateway.model.dto.Message;
import okhttp3.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Service for generating embeddings using Gemini's text-embedding-004 model
 * FREE with no usage limits
 */
@Service
public class EmbeddingService {

  private final OkHttpClient httpClient;
  private final ObjectMapper objectMapper;
  private final String geminiApiKey;
  private final String geminiEndpoint;

  private static final String EMBEDDING_MODEL = "text-embedding-004";
  private static final MediaType JSON = MediaType.get("application/json; charset=utf-8");

  public EmbeddingService(
      @Value("${llm-gateway.providers.gemini.api-key}") String geminiApiKey,
      @Value("${llm-gateway.providers.gemini.endpoint}") String geminiEndpoint,
      ObjectMapper objectMapper) {
    this.httpClient = new OkHttpClient();
    this.objectMapper = objectMapper;
    this.geminiApiKey = geminiApiKey;
    this.geminiEndpoint = geminiEndpoint;
  }

  /**
   * Generate embedding for a list of messages
   * Returns a float array of 768 dimensions
   */
  public float[] generateEmbedding(List<Message> messages) throws IOException {
    // Concatenate all messages into a single text
    String text = concatenateMessages(messages);

    // Call Gemini Embedding API
    String url = geminiEndpoint + "/models/" + EMBEDDING_MODEL + ":embedContent?key=" + geminiApiKey;

    Map<String, Object> requestBody = new HashMap<>();
    Map<String, String> content = new HashMap<>();
    content.put("content", text);
    requestBody.put("model", "models/" + EMBEDDING_MODEL);
    requestBody.put("content", Map.of("parts", List.of(Map.of("text", text))));

    String jsonBody = objectMapper.writeValueAsString(requestBody);

    Request request = new Request.Builder()
        .url(url)
        .post(RequestBody.create(jsonBody, JSON))
        .build();

    try (Response response = httpClient.newCall(request).execute()) {
      if (!response.isSuccessful()) {
        throw new IOException("Embedding API call failed: " + response);
      }

      String responseBody = response.body().string();
      JsonNode root = objectMapper.readTree(responseBody);
      JsonNode valuesNode = root.path("embedding").path("values");

      if (valuesNode.isMissingNode() || !valuesNode.isArray()) {
        throw new IOException("Invalid embedding response format");
      }

      float[] embedding = new float[valuesNode.size()];
      for (int i = 0; i < valuesNode.size(); i++) {
        embedding[i] = (float) valuesNode.get(i).asDouble();
      }

      return embedding;
    }
  }

  /**
   * Convert float array to PostgreSQL vector string format: '[0.1,0.2,0.3,...]'
   */
  public String embeddingToString(float[] embedding) {
    StringBuilder sb = new StringBuilder("[");
    for (int i = 0; i < embedding.length; i++) {
      if (i > 0)
        sb.append(",");
      sb.append(embedding[i]);
    }
    sb.append("]");
    return sb.toString();
  }

  /**
   * Concatenate messages into a single text for embedding
   */
  private String concatenateMessages(List<Message> messages) {
    return messages.stream()
        .map(msg -> msg.getRole() + ": " + msg.getContent())
        .collect(Collectors.joining("\n"));
  }
}
