package com.yash.ai.role_based_llm_platform.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.List;

@Component
public class OllamaClient {

    private final RestClient restClient;

    @Value("${ollama.model:llama3.2}")
    private String model;

    public OllamaClient(
            @Value("${ollama.base-url:http://localhost:11434}") String baseUrl,
            @Value("${ollama.timeout-seconds:300}") int timeoutSeconds) {

        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(10_000);                      // 10s connect timeout
        factory.setReadTimeout(timeoutSeconds * 1000);          // configurable read timeout

        this.restClient = RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(factory)
                .build();
    }

    /**
     * Returns the effective model name — uses requestedModel if provided, otherwise the default.
     * Useful for callers that need to know which model was actually used.
     */
    public String resolveModel(String requestedModel) {
        return (requestedModel != null && !requestedModel.isBlank()) ? requestedModel : this.model;
    }

    /**
     * Sends a chat prompt to Ollama using the default model from application.properties.
     */
    public String chat(String systemPrompt, String userMessage) {
        return chat(systemPrompt, userMessage, null);
    }

    /**
     * Sends a chat prompt to Ollama.
     *
     * @param systemPrompt  context/instructions for the model
     * @param userMessage   the actual user message / prompt
     * @param requestedModel specific model to use — if null/blank uses the default from properties
     * @return LLM answer as plain text
     */
    public String chat(String systemPrompt, String userMessage, String requestedModel) {
        String resolvedModel = (requestedModel != null && !requestedModel.isBlank())
                ? requestedModel
                : this.model;

        OllamaRequest request = new OllamaRequest();
        request.setModel(resolvedModel);
        request.setStream(false);
        request.setMessages(List.of(
                new OllamaMessage("system", systemPrompt),
                new OllamaMessage("user", userMessage)
        ));

        OllamaResponse response = restClient.post()
                .uri("/api/chat")
                .body(request)
                .retrieve()
                .body(OllamaResponse.class);

        if (response == null || response.getMessage() == null) {
            throw new RuntimeException("Empty response from Ollama");
        }
        return response.getMessage().getContent();
    }

    // ------------------------------------------------------------------ //
    //  Inner request / response models
    // ------------------------------------------------------------------ //

    @Data
    static class OllamaRequest {
        private String model;
        private boolean stream;
        private List<OllamaMessage> messages;
    }

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    static class OllamaResponse {
        private OllamaMessage message;
    }

    @Data
    static class OllamaMessage {
        private String role;
        private String content;

        OllamaMessage() {}

        OllamaMessage(String role, String content) {
            this.role = role;
            this.content = content;
        }
    }
}
