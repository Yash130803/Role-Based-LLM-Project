package com.yash.ai.role_based_llm_platform.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Stores every API exception so errors can be reviewed later.
 *
 * Table: api_error_log
 *  id               SERIAL PK
 *  uuid             UUID UNIQUE
 *  username         VARCHAR   -- who triggered the error (null if user unknown)
 *  endpoint         VARCHAR   -- e.g. "POST /ai/chat"
 *  http_method      VARCHAR   -- GET / POST etc.
 *  error_type       VARCHAR   -- exception class name, e.g. "RuntimeException"
 *  error_message    TEXT      -- exception message
 *  stack_trace      TEXT      -- full stack trace
 *  request_payload  TEXT      -- request body (for debugging)
 *  occurred_at      TIMESTAMP
 */
@Entity
@Table(name = "api_error_log",
        indexes = {
                @Index(name = "idx_error_log_username",  columnList = "username"),
                @Index(name = "idx_error_log_endpoint",  columnList = "endpoint"),
                @Index(name = "idx_error_log_occurred",  columnList = "occurred_at"),
                @Index(name = "idx_error_log_type",      columnList = "error_type")
        })
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ApiErrorLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Integer id;

    @Column(name = "uuid", unique = true, nullable = false)
    private UUID uuid;

    @Column(name = "username")
    private String username;

    @Column(name = "endpoint")
    private String endpoint;

    @Column(name = "http_method", length = 10)
    private String httpMethod;

    @Column(name = "error_type")
    private String errorType;

    @Column(name = "error_message", columnDefinition = "TEXT")
    private String errorMessage;

    @Column(name = "stack_trace", columnDefinition = "TEXT")
    private String stackTrace;

    @Column(name = "request_payload", columnDefinition = "TEXT")
    private String requestPayload;

    @Column(name = "occurred_at", nullable = false)
    private LocalDateTime occurredAt;
}
