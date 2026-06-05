package com.yash.ai.role_based_llm_platform.dto;

import lombok.Data;

@Data
public class ChatRequest {
    private String username;  // identifies the user
    private String message;   // the question to ask the LLM
    /**
     * Optional — which Ollama model to use.
     * e.g. "llama3.2:3b" or "deepseek-coder:6.7b"
     * If null or blank, falls back to ollama.model in application.properties
     */
    private String model;
}
