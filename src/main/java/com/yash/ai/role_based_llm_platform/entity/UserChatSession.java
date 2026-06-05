package com.yash.ai.role_based_llm_platform.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * One row per user. Accumulates all their chat Q&A pairs in a JSONB column.
 *
 * Table structure:
 *  id          SERIAL PRIMARY KEY
 *  uuid        UUID UNIQUE NOT NULL
 *  username    VARCHAR
 *  user_id     UUID FK -> users.uuid
 *  chat_log    JSONB   -- list of { question, answer, askedAt }
 *  created_at  TIMESTAMP
 *  updated_at  TIMESTAMP
 */
@Entity
@Table(name = "user_chat_session",
        indexes = {
                @Index(name = "idx_session_username", columnList = "username"),
                @Index(name = "idx_session_user_id",  columnList = "user_id")
        })
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class UserChatSession {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Integer id;

    @Column(name = "uuid", unique = true, nullable = false)
    private UUID uuid;

    @Column(name = "username", nullable = false)
    private String username;

    // ---- Relationship to Users ----
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", referencedColumnName = "uuid", nullable = false)
    private Users user;

    /**
     * JSONB column — stores the full list of ChatEntry objects.
     * Hibernate maps List<ChatEntry> <-> JSONB automatically via @JdbcTypeCode.
     */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "chat_log", columnDefinition = "jsonb")
    @Builder.Default
    private List<ChatEntry> chatLog = new ArrayList<>();

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @PrePersist
    void onCreate() {
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }
}
