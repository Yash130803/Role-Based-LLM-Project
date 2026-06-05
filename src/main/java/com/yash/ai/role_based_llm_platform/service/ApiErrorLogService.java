package com.yash.ai.role_based_llm_platform.service;

import com.yash.ai.role_based_llm_platform.entity.ApiErrorLog;
import com.yash.ai.role_based_llm_platform.repo.ApiErrorLogRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class ApiErrorLogService {

    private final ApiErrorLogRepository errorLogRepository;

    /**
     * Persists an error log entry asynchronously — runs in a separate thread
     * so it never adds latency to the HTTP error response.
     * Uses REQUIRES_NEW so the error log commit is independent of any
     * rolled-back transaction on the main request.
     */
    @Async
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void logError(String username,
                         String httpMethod,
                         String endpoint,
                         String requestPayload,
                         Exception ex) {
        try {
            ApiErrorLog entry = ApiErrorLog.builder()
                    .uuid(UUID.randomUUID())
                    .username(username)
                    .httpMethod(httpMethod)
                    .endpoint(endpoint)
                    .errorType(ex.getClass().getSimpleName())
                    .errorMessage(ex.getMessage())
                    .stackTrace(extractStackTrace(ex))
                    .requestPayload(truncate(requestPayload, 2000))
                    .occurredAt(LocalDateTime.now())
                    .build();

            errorLogRepository.save(entry);
            log.debug("Error log saved for endpoint={} user={} type={}",
                    endpoint, username, ex.getClass().getSimpleName());

        } catch (Exception saveEx) {
            // Never let error logging itself crash the app
            log.error("Failed to persist error log entry: {}", saveEx.getMessage());
        }
    }

    // ------------------------------------------------------------------ //
    //  Query methods (for the error log controller)
    // ------------------------------------------------------------------ //

    public List<ApiErrorLog> getByUser(String username) {
        return errorLogRepository.findByUsername(username);
    }

    public List<ApiErrorLog> getByEndpoint(String endpoint) {
        return errorLogRepository.findByEndpoint(endpoint);
    }

    public List<ApiErrorLog> getByErrorType(String errorType) {
        return errorLogRepository.findByErrorType(errorType);
    }

    public List<ApiErrorLog> search(String username, String endpoint, String errorType) {
        return errorLogRepository.search(username, endpoint, errorType);
    }

    public List<ApiErrorLog> getRecent(int limit) {
        return errorLogRepository.findAll(limit);
    }

    // ------------------------------------------------------------------ //
    //  Helpers
    // ------------------------------------------------------------------ //

    private String extractStackTrace(Exception ex) {
        StringWriter sw = new StringWriter();
        ex.printStackTrace(new PrintWriter(sw));
        // Keep first 4000 chars to avoid huge DB entries
        return truncate(sw.toString(), 4000);
    }

    private String truncate(String value, int maxLength) {
        if (value == null) return null;
        return value.length() <= maxLength ? value : value.substring(0, maxLength) + "...[truncated]";
    }
}
