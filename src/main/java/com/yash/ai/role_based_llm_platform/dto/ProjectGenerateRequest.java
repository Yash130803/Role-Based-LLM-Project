package com.yash.ai.role_based_llm_platform.dto;

import lombok.Data;

@Data
public class ProjectGenerateRequest {

    /** Who is triggering the generation */
    private String username;

    /** Name of the frontend project folder to create, e.g. "my-react-app" */
    private String projectName;

    /**
     * Frontend framework: REACT, VUE, ANGULAR, HTML
     */
    private String framework;

    /**
     * Natural language description of what to build.
     * e.g. "Build a login, dashboard, and user management page"
     */
    private String prompt;

    /**
     * Absolute path where the frontend project folder will be created on this machine.
     * e.g. "D:/dev/frontends"
     * Result: D:/dev/frontends/my-react-app/...
     */
    private String outputPath;

    /**
     * Logical name of the backend service this frontend is being built for.
     * e.g. "user-service", "role-based-llm-platform"
     * Stored in DB for tracking.
     */
    private String backendServiceName;

    /**
     * Absolute path to the backend service source code on this machine.
     * e.g. "D:/projects/role-based-llm-platform/src"
     *
     * If provided, the service will READ all .java/.py/.ts controller/route files
     * from this path and feed them to the LLM so it can generate the frontend
     * wired to the exact real endpoints, request bodies, and response shapes.
     */
    private String backendServicePath;

    /**
     * Optional — which Ollama model to use for code generation.
     * e.g. "llama3.2:3b" or "deepseek-coder:6.7b"
     * If null or blank, falls back to ollama.model in application.properties
     */
    private String model;
}
