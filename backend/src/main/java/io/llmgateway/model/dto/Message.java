package io.llmgateway.model.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Message in a chat completion (system, user, assistant)
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Message {

  private String role; // system, user, assistant

  private String content;

  private String name; // Optional function name
}
