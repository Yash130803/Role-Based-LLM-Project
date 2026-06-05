package com.yash.ai.role_based_llm_platform.dto;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Data
@Builder
public class ProjectGenerateResponse {
    private UUID   projectUuid;
    private String projectName;
    private String framework;
    private String frontendPath;
    private String backendServiceName;
    private String backendServicePath;
    private String modelUsed;           // which Ollama model generated this project
    private int    totalFilesGenerated;
    private List<GeneratedFile> files;
    private String setupInstructions;
    private LocalDateTime generatedAt;
}
