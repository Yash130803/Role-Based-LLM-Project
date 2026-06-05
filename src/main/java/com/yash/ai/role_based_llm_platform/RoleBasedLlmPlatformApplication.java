package com.yash.ai.role_based_llm_platform;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Main class sits at the ROOT package — Spring Boot auto-scans all subpackages:
 *  controller, service, repo, client, entity, dto
 * No @EnableJpaRepositories or @EntityScan needed.
 */
@SpringBootApplication
public class RoleBasedLlmPlatformApplication {

    public static void main(String[] args) {
        SpringApplication.run(RoleBasedLlmPlatformApplication.class, args);
    }

}
