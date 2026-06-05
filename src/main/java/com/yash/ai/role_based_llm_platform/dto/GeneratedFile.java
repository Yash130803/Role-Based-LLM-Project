package com.yash.ai.role_based_llm_platform.dto;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class GeneratedFile {
    /** Relative path inside the project, e.g. "src/components/Login.jsx" */
    private String relativePath;
    /** Full absolute path where it was written on disk */
    private String absolutePath;
    /** Size in bytes */
    private long sizeBytes;
}
