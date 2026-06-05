package com.yash.ai.role_based_llm_platform.dto;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class ChatResponse {
    private String username;
    private String message;
    private String response;
    private String modelUsed;   // which Ollama model answered this
    private LocalDateTime askedAt;
}
