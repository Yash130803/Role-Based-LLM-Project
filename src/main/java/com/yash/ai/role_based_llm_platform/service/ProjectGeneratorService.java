package com.yash.ai.role_based_llm_platform.service;

import com.yash.ai.role_based_llm_platform.client.OllamaClient;
import com.yash.ai.role_based_llm_platform.dto.GeneratedFile;
import com.yash.ai.role_based_llm_platform.dto.ProjectGenerateRequest;
import com.yash.ai.role_based_llm_platform.dto.ProjectGenerateResponse;
import com.yash.ai.role_based_llm_platform.dto.ProjectSummary;
import com.yash.ai.role_based_llm_platform.entity.GeneratedProject;
import com.yash.ai.role_based_llm_platform.entity.Users;
import com.yash.ai.role_based_llm_platform.repo.GeneratedProjectRepository;
import com.yash.ai.role_based_llm_platform.repo.UsersRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.*;
import java.nio.file.attribute.BasicFileAttributes;
import java.time.LocalDateTime;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProjectGeneratorService {

    private final OllamaClient ollamaClient;
    private final UsersRepository usersRepository;
    private final GeneratedProjectRepository projectRepository;

    // File extensions to read from the backend source tree
    private static final Set<String> READABLE_EXTENSIONS = Set.of(
            ".java", ".kt", ".py", ".ts", ".js", ".go", ".cs", ".rb", ".php"
    );
    // Max chars of backend code to feed the LLM (avoid context overflow)
    private static final int MAX_BACKEND_CONTEXT_CHARS = 12_000;

    private static final Pattern FILE_BLOCK_PATTERN =
            Pattern.compile("===FILE:\\s*(.+?)===\\s*\\n([\\s\\S]*?)===END===", Pattern.MULTILINE);
    private static final Pattern SETUP_BLOCK_PATTERN =
            Pattern.compile("===SETUP===\\s*\\n([\\s\\S]*?)===END===", Pattern.MULTILINE);

    // ------------------------------------------------------------------ //
    //  GENERATE
    // ------------------------------------------------------------------ //

    @Transactional
    public ProjectGenerateResponse generate(ProjectGenerateRequest request) {
        // 1. Resolve user
        Users user = usersRepository.findByUsername(request.getUsername())
                .orElseThrow(() -> new RuntimeException("User not found: " + request.getUsername()));

        // 2. Resolve output path
        Path projectRoot = resolveProjectRoot(request.getOutputPath(), request.getProjectName());

        // 3. Read actual backend source code if path is provided
        String backendCode = readBackendSourceCode(request.getBackendServicePath());

        // 4. Build prompts
        String systemPrompt = buildSystemPrompt(request.getFramework(), user);
        String userPrompt   = buildUserPrompt(request, backendCode);

        log.info("Generating '{}' ({}) for user '{}' backed by '{}' → writing to '{}'",
                request.getProjectName(), request.getFramework(),
                user.getUsername(), request.getBackendServiceName(), projectRoot);

        // 5. Call LLM — use model from request if provided, else default
        String llmResponse = ollamaClient.chat(systemPrompt, userPrompt, request.getModel());
        String modelUsed = ollamaClient.resolveModel(request.getModel());
        log.debug("LLM response length: {} chars, model: {}", llmResponse.length(), modelUsed);

        // 6. Parse and write files to disk
        List<GeneratedFile> writtenFiles = parseAndWriteFiles(llmResponse, projectRoot);
        String setupInstructions = parseSetupInstructions(llmResponse);

        // 7. Persist project record to DB
        UUID projectUuid = UUID.randomUUID();
        GeneratedProject record = GeneratedProject.builder()
                .uuid(projectUuid)
                .projectName(request.getProjectName())
                .framework(request.getFramework())
                .frontendPath(projectRoot.toAbsolutePath().toString())
                .backendServiceName(request.getBackendServiceName())
                .backendServicePath(request.getBackendServicePath())
                .prompt(request.getPrompt())
                .setupInstructions(setupInstructions)
                .generatedFiles(toFileEntries(writtenFiles))
                .user(user)
                .build();

        projectRepository.save(record);
        log.info("Saved project record uuid={}, files={}", projectUuid, writtenFiles.size());

        return ProjectGenerateResponse.builder()
                .projectUuid(projectUuid)
                .projectName(request.getProjectName())
                .framework(request.getFramework())
                .frontendPath(projectRoot.toAbsolutePath().toString())
                .backendServiceName(request.getBackendServiceName())
                .backendServicePath(request.getBackendServicePath())
                .modelUsed(modelUsed)
                .totalFilesGenerated(writtenFiles.size())
                .files(writtenFiles)
                .setupInstructions(setupInstructions)
                .generatedAt(LocalDateTime.now())
                .build();
    }

    // ------------------------------------------------------------------ //
    //  LIST / QUERY
    // ------------------------------------------------------------------ //

    public List<ProjectSummary> listByUser(String username) {
        Users user = usersRepository.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("User not found: " + username));
        return projectRepository.findByUser(user)
                .stream().map(this::toSummary).collect(Collectors.toList());
    }

    public List<ProjectSummary> listByBackendService(String backendServiceName) {
        return projectRepository.findByBackendServiceName(backendServiceName)
                .stream().map(this::toSummary).collect(Collectors.toList());
    }

    public List<ProjectSummary> search(String username, String framework, String backendServiceName) {
        Users user = null;
        if (username != null && !username.isBlank()) {
            user = usersRepository.findByUsername(username).orElse(null);
        }
        return projectRepository.search(user, framework, backendServiceName)
                .stream().map(this::toSummary).collect(Collectors.toList());
    }

    // ------------------------------------------------------------------ //
    //  Backend source code reader
    // ------------------------------------------------------------------ //

    /**
     * Walks the backend project directory, reads controller/route/handler files,
     * and concatenates their content into a single context string for the LLM.
     * Prioritizes files with "controller", "route", "handler", "api" in their names.
     */
    private String readBackendSourceCode(String backendServicePath) {
        if (backendServicePath == null || backendServicePath.isBlank()) {
            return null;
        }

        Path root = Paths.get(backendServicePath);
        if (!Files.exists(root) || !Files.isDirectory(root)) {
            log.warn("Backend path does not exist or is not a directory: {}", backendServicePath);
            return null;
        }

        // Collect all readable source files
        List<Path> allFiles = new ArrayList<>();
        try {
            Files.walkFileTree(root, new SimpleFileVisitor<>() {
                @Override
                public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) {
                    String name = file.getFileName().toString().toLowerCase();
                    String ext  = name.contains(".") ? name.substring(name.lastIndexOf('.')) : "";
                    if (READABLE_EXTENSIONS.contains(ext)) {
                        allFiles.add(file);
                    }
                    return FileVisitResult.CONTINUE;
                }
                @Override
                public FileVisitResult visitFileFailed(Path file, IOException exc) {
                    return FileVisitResult.CONTINUE;
                }
            });
        } catch (IOException e) {
            log.warn("Error walking backend path: {}", e.getMessage());
            return null;
        }

        // Sort: controller/route/api/handler files first (most useful for LLM)
        allFiles.sort((a, b) -> {
            int scoreA = priorityScore(a.getFileName().toString());
            int scoreB = priorityScore(b.getFileName().toString());
            return Integer.compare(scoreB, scoreA); // descending — highest priority first
        });

        // Build context string up to MAX_BACKEND_CONTEXT_CHARS
        StringBuilder context = new StringBuilder();
        context.append("=== BACKEND SOURCE CODE ===\n\n");

        for (Path file : allFiles) {
            if (context.length() >= MAX_BACKEND_CONTEXT_CHARS) break;
            try {
                String relativePath = root.relativize(file).toString().replace("\\", "/");
                String content = Files.readString(file);

                String block = String.format("// FILE: %s\n%s\n\n", relativePath, content);
                int remaining = MAX_BACKEND_CONTEXT_CHARS - context.length();
                if (remaining <= 0) break;

                context.append(block, 0, Math.min(block.length(), remaining));
            } catch (IOException e) {
                log.warn("Could not read file {}: {}", file, e.getMessage());
            }
        }

        log.info("Read {} chars of backend code from {} files at '{}'",
                context.length(), allFiles.size(), backendServicePath);
        return context.toString();
    }

    /** Higher score = read first. Controllers/routes are most important for the LLM. */
    private int priorityScore(String filename) {
        String lower = filename.toLowerCase();
        if (lower.contains("controller")) return 10;
        if (lower.contains("route"))      return 9;
        if (lower.contains("router"))     return 9;
        if (lower.contains("handler"))    return 8;
        if (lower.contains("api"))        return 7;
        if (lower.contains("resource"))   return 6;
        if (lower.contains("endpoint"))   return 6;
        if (lower.contains("dto"))        return 5;
        if (lower.contains("request"))    return 4;
        if (lower.contains("response"))   return 4;
        if (lower.contains("service"))    return 3;
        return 1;
    }

    // ------------------------------------------------------------------ //
    //  Prompt building
    // ------------------------------------------------------------------ //

    private String buildSystemPrompt(String framework, Users user) {
        return String.format("""
                You are an expert frontend developer specializing in %s.
                The developer requesting this is '%s' (username: %s).

                CRITICAL — Follow this EXACT output format. No exceptions.

                Every file must be wrapped like:
                ===FILE: <relative/path/to/file>===
                <complete file content>
                ===END===

                After all files, add:
                ===SETUP===
                <step by step install and run instructions>
                ===END===

                Rules:
                - Output ONLY the file blocks and setup block. Zero prose outside blocks.
                - Include ALL files: components, pages, styles, config, package.json, index.html, vite.config.js etc.
                - Write complete, working, production-ready code. No placeholders, no TODOs.
                - Use modern best practices for %s (hooks, functional components, etc.).
                - All API calls must use fetch() or axios with async/await and proper error handling.
                - Show loading states and error messages in the UI.
                - Style using CSS modules or scoped styles. No external CDN links.
                - Wire ALL pages to the exact API endpoints extracted from the backend code provided.
                """,
                framework, user.getName(), user.getUsername(), framework);
    }

    private String buildUserPrompt(ProjectGenerateRequest request, String backendCode) {
        StringBuilder sb = new StringBuilder();
        sb.append("Project name: ").append(request.getProjectName()).append("\n");
        sb.append("Framework: ").append(request.getFramework()).append("\n");

        if (request.getBackendServiceName() != null) {
            sb.append("Backend service: ").append(request.getBackendServiceName()).append("\n");
        }

        sb.append("\nRequirements:\n").append(request.getPrompt());

        if (backendCode != null && !backendCode.isBlank()) {
            sb.append("\n\n")
              .append("The following is the ACTUAL backend source code. ")
              .append("Analyse every controller, DTO, and service to understand all available endpoints, ")
              .append("their HTTP methods, request bodies, path variables, query params, and response shapes. ")
              .append("Wire the entire frontend to these exact endpoints.\n\n")
              .append(backendCode);
        }

        return sb.toString();
    }

    // ------------------------------------------------------------------ //
    //  File parsing & writing
    // ------------------------------------------------------------------ //

    private List<GeneratedFile> parseAndWriteFiles(String llmResponse, Path projectRoot) {
        List<GeneratedFile> result = new ArrayList<>();
        Matcher matcher = FILE_BLOCK_PATTERN.matcher(llmResponse);

        while (matcher.find()) {
            String relativePath = matcher.group(1).trim();
            String content      = stripCodeFences(matcher.group(2).stripTrailing());

            Path filePath = projectRoot.resolve(relativePath).normalize();
            if (!filePath.startsWith(projectRoot)) {
                log.warn("Skipping path-traversal attempt: {}", relativePath);
                continue;
            }

            try {
                Files.createDirectories(filePath.getParent());
                Files.writeString(filePath, content);
                result.add(GeneratedFile.builder()
                        .relativePath(relativePath)
                        .absolutePath(filePath.toAbsolutePath().toString())
                        .sizeBytes(Files.size(filePath))
                        .build());
                log.info("Written: {}", filePath);
            } catch (IOException e) {
                throw new RuntimeException("Failed to write file: " + relativePath, e);
            }
        }

        // Fallback: save raw LLM output if format wasn't followed
        if (result.isEmpty()) {
            log.warn("LLM did not follow expected format. Saving raw output.");
            Path rawFile = projectRoot.resolve("llm_raw_output.txt");
            try {
                Files.createDirectories(projectRoot);
                Files.writeString(rawFile, llmResponse);
                result.add(GeneratedFile.builder()
                        .relativePath("llm_raw_output.txt")
                        .absolutePath(rawFile.toAbsolutePath().toString())
                        .sizeBytes(Files.size(rawFile))
                        .build());
            } catch (IOException e) {
                throw new RuntimeException("Failed to write raw output", e);
            }
        }

        return result;
    }

    private String parseSetupInstructions(String llmResponse) {
        Matcher m = SETUP_BLOCK_PATTERN.matcher(llmResponse);
        return m.find() ? m.group(1).strip() : "No setup instructions provided.";
    }

    private String stripCodeFences(String content) {
        Pattern fence = Pattern.compile("^```[a-zA-Z]*\\n([\\s\\S]*?)\\n?```$", Pattern.MULTILINE);
        Matcher m = fence.matcher(content.strip());
        return m.matches() ? m.group(1) : content;
    }

    // ------------------------------------------------------------------ //
    //  Helpers
    // ------------------------------------------------------------------ //

    private Path resolveProjectRoot(String outputPath, String projectName) {
        if (outputPath == null || outputPath.isBlank())
            throw new RuntimeException("outputPath is required");
        if (projectName == null || projectName.isBlank())
            throw new RuntimeException("projectName is required");

        String safeName = projectName.replaceAll("[^a-zA-Z0-9_\\-]", "_");
        Path root = Paths.get(outputPath).resolve(safeName).normalize();
        try {
            Files.createDirectories(root);
        } catch (IOException e) {
            throw new RuntimeException("Cannot create project directory: " + root, e);
        }
        return root;
    }

    private List<GeneratedProject.FileEntry> toFileEntries(List<GeneratedFile> files) {
        return files.stream()
                .map(f -> GeneratedProject.FileEntry.builder()
                        .relativePath(f.getRelativePath())
                        .absolutePath(f.getAbsolutePath())
                        .sizeBytes(f.getSizeBytes())
                        .build())
                .collect(Collectors.toList());
    }

    private ProjectSummary toSummary(GeneratedProject p) {
        return ProjectSummary.builder()
                .projectUuid(p.getUuid())
                .projectName(p.getProjectName())
                .framework(p.getFramework())
                .frontendPath(p.getFrontendPath())
                .backendServiceName(p.getBackendServiceName())
                .backendServicePath(p.getBackendServicePath())
                .totalFiles(p.getGeneratedFiles() != null ? p.getGeneratedFiles().size() : 0)
                .createdAt(p.getCreatedAt())
                .updatedAt(p.getUpdatedAt())
                .build();
    }
}
