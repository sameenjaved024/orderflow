package com.orderflow.ai.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestTemplate;

/**
 * Application configuration beans.
 *
 * RestTemplate — used by OpenAiClient for HTTP calls to OpenAI API.
 * Declared as a bean so it can be injected and mocked in tests.
 *
 * ObjectMapper — configured with JavaTimeModule so Java 8 date/time
 * types (Instant, LocalDateTime) serialize correctly to JSON.
 * Without JavaTimeModule, Instant serializes as an array of numbers
 * instead of a readable ISO-8601 string.
 */
@Configuration
public class AppConfig {

    @Bean
    public RestTemplate restTemplate() {
        return new RestTemplate();
    }

    @Bean
    public ObjectMapper objectMapper() {
        ObjectMapper mapper = new ObjectMapper();
        mapper.registerModule(new JavaTimeModule());
        return mapper;
    }
}