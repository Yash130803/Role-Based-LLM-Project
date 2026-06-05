package com.yash.ai.role_based_llm_platform.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

@Configuration
public class JacksonConfig {

    /**
     * Registers JavaTimeModule on the Jackson 2 ObjectMapper (com.fasterxml).
     * Hibernate uses this ObjectMapper internally to serialize JSONB columns.
     * Without it, LocalDateTime in ChatEntry/GeneratedProject throws:
     * "Java 8 date/time type not supported by default"
     *
     * @Primary ensures this bean is used by both Hibernate and Spring MVC.
     */
    @Bean
    @Primary
    public ObjectMapper objectMapper() {
        ObjectMapper mapper = new ObjectMapper();
        mapper.registerModule(new JavaTimeModule());
        mapper.disable(com.fasterxml.jackson.databind.SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        return mapper;
    }
}
