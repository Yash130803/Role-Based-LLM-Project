package com.yash.ai.role_based_llm_platform.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Represents a single Q&A pair stored inside the JSONB 'chat_log' column.
 * Each entry holds the question, the LLM answer, and the exact timestamp.
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ChatEntry {

    private String question;
    private String answer;
    private LocalDateTime askedAt;
}
