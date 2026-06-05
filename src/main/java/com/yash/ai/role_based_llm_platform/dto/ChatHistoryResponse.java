package com.yash.ai.role_based_llm_platform.dto;

import com.yash.ai.role_based_llm_platform.entity.ChatEntry;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
public class ChatHistoryResponse {
    private String username;
    private int totalQuestions;
    private LocalDateTime firstChatAt;
    private LocalDateTime lastChatAt;
    private List<ChatEntry> chatLog;  // full list ordered newest-first
}
