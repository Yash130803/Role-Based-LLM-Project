package com.yash.ai.role_based_llm_platform.entity;

import jakarta.persistence.*;
import lombok.*;

import java.util.UUID;

@Table(name = "users")
@AllArgsConstructor
@NoArgsConstructor
@Data
@Builder
@Entity
public class Users {

    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Integer id ;

    @Id
    @Column(name = "uuid")
    private UUID uuid;

    @Column(name = "name")
    private String name;

    @Column(name = "username")
    private String username;

    @Column(name = "email")
    private String email;

    @Column(name = "login_count")
    private Integer loginCount;

    @Column(name = "is_active")
    private Boolean isActive;

}
