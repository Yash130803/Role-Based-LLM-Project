package com.yash.ai.role_based_llm_platform.controller;

import com.yash.ai.role_based_llm_platform.dto.ChatHistoryResponse;
import com.yash.ai.role_based_llm_platform.dto.ChatRequest;
import com.yash.ai.role_based_llm_platform.dto.ChatResponse;
import com.yash.ai.role_based_llm_platform.service.AIService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/ai")
@RequiredArgsConstructor
public class AIController {

    private final AIService aiService;

    /**
     * POST /ai/chat
     * {
     *   "username": "john_doe",
     *   "message": "Explain polymorphism in Java"
     * }
     */
    @PostMapping("/chat")
    public ResponseEntity<ChatResponse> aiChat(@RequestBody ChatRequest request) {
        return ResponseEntity.ok(aiService.chat(request));
    }

    /**
     * GET /ai/history?username=john_doe
     * Returns the full chat history for the user stored as JSONB,
     * sorted newest-first.
     */
    @GetMapping("/history")
    public ResponseEntity<ChatHistoryResponse> getChatHistory(@RequestParam String username) {
        return ResponseEntity.ok(aiService.getChatHistory(username));
    }
}
