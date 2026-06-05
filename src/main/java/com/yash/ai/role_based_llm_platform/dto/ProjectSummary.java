package com.yash.ai.role_based_llm_platform.dto;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.UUID;

/** Lightweight summary for listing projects — no file details */
@Data
@Builder
public class ProjectSummary {
    private UUID   projectUuid;
    private String projectName;
    private String framework;
    private String frontendPath;
    private String backendServiceName;
    private String backendServicePath;
    private int    totalFiles;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
