package io.llmgateway.model.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * OpenAI-compatible chat completion request
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ChatCompletionRequest {

  private String model;

  private List<Message> messages;

  @JsonProperty("temperature")
  @Builder.Default
  private Double temperature = 1.0;

  @JsonProperty("max_tokens")
  private Integer maxTokens;

  @JsonProperty("top_p")
  private Double topP;

  @JsonProperty("frequency_penalty")
  private Double frequencyPenalty;

  @JsonProperty("presence_penalty")
  private Double presencePenalty;

  private Boolean stream;

  private List<String> stop;

  @JsonProperty("n")
  @Builder.Default
  private Integer n = 1;
}
