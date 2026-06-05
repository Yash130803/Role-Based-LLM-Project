package com.yash.ai.role_based_llm_platform.service;

import com.yash.ai.role_based_llm_platform.client.OllamaClient;
import com.yash.ai.role_based_llm_platform.dto.ChatHistoryResponse;
import com.yash.ai.role_based_llm_platform.dto.ChatRequest;
import com.yash.ai.role_based_llm_platform.dto.ChatResponse;
import com.yash.ai.role_based_llm_platform.entity.ChatEntry;
import com.yash.ai.role_based_llm_platform.entity.UserChatSession;
import com.yash.ai.role_based_llm_platform.entity.Users;
import com.yash.ai.role_based_llm_platform.repo.UserChatSessionRepository;
import com.yash.ai.role_based_llm_platform.repo.UsersRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AIService {

    private final OllamaClient ollamaClient;
    private final UsersRepository usersRepository;
    private final UserChatSessionRepository sessionRepository;

    @Transactional
    public ChatResponse chat(ChatRequest request) {
        // 1. Resolve user
        Users user = usersRepository.findByUsername(request.getUsername())
                .orElseThrow(() -> new RuntimeException("User not found: " + request.getUsername()));

        // 2. Build system prompt with user context
        String systemPrompt = buildSystemPrompt(user);

        // 3. Call local LLM — use model from request if provided, else default
        String llmAnswer = ollamaClient.chat(systemPrompt, request.getMessage(), request.getModel());

        // 4. Create the new chat entry
        LocalDateTime now = LocalDateTime.now();
        String modelUsed = ollamaClient.resolveModel(request.getModel());
        ChatEntry entry = ChatEntry.builder()
                .question(request.getMessage())
                .answer(llmAnswer)
                .askedAt(now)
                .build();

        // 5. Find existing session or create a new one, then append the entry
        UserChatSession session = sessionRepository.findByUser(user)
                .orElseGet(() -> UserChatSession.builder()
                        .uuid(UUID.randomUUID())
                        .username(user.getUsername())
                        .user(user)
                        .chatLog(new ArrayList<>())
                        .build());

        session.getChatLog().add(entry);
        sessionRepository.save(session);

        // 6. Return response
        return ChatResponse.builder()
                .username(user.getUsername())
                .message(request.getMessage())
                .response(llmAnswer)
                .modelUsed(modelUsed)
                .askedAt(now)
                .build();
    }

    public ChatHistoryResponse getChatHistory(String username) {
        Users user = usersRepository.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("User not found: " + username));

        UserChatSession session = sessionRepository.findByUser(user)
                .orElse(UserChatSession.builder()
                        .username(username)
                        .chatLog(new ArrayList<>())
                        .build());

        List<ChatEntry> log = session.getChatLog();

        // Sort newest first for the response
        List<ChatEntry> sorted = log.stream()
                .sorted(Comparator.comparing(ChatEntry::getAskedAt).reversed())
                .toList();

        LocalDateTime first = log.stream()
                .map(ChatEntry::getAskedAt)
                .min(Comparator.naturalOrder())
                .orElse(null);

        LocalDateTime last = log.stream()
                .map(ChatEntry::getAskedAt)
                .max(Comparator.naturalOrder())
                .orElse(null);

        return ChatHistoryResponse.builder()
                .username(username)
                .totalQuestions(log.size())
                .firstChatAt(first)
                .lastChatAt(last)
                .chatLog(sorted)
                .build();
    }

    private String buildSystemPrompt(Users user) {
        return String.format(
                "You are a helpful AI assistant. " +
                "The user asking this question is '%s' (username: %s, email: %s). " +
                "Tailor your response appropriately for this user. " +
                "Be concise, accurate, and helpful.",
                user.getName(), user.getUsername(), user.getEmail()
        );
    }
}
