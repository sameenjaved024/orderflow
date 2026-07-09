package com.orderflow.ai.config;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.util.Optional;

/**
 * Thin HTTP wrapper around the OpenAI Chat Completions API.
 *
 * Why RestTemplate instead of WebClient:
 * ai-service is a simple synchronous service — no reactive stack needed.
 * RestTemplate is simpler and sufficient here.
 *
 * Why Optional return type:
 * If no API key is configured the method returns empty immediately.
 * AnomalyDetectionService handles the empty case with a fallback response.
 * This means the service degrades gracefully — never throws to the caller.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class OpenAiClient {

    private static final String OPENAI_API_URL =
            "https://api.openai.com/v1/chat/completions";
    private static final String MODEL = "gpt-4o-mini";

    @Value("${openai.api-key:}")
    private String apiKey;

    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;

    /**
     * Sends a prompt to GPT-4o-mini and returns the raw response text.
     * Returns empty if the API key is not configured.
     */
    public Optional<String> complete(String userPrompt, int maxTokens) {
        if (apiKey == null || apiKey.isBlank()) {
            log.warn("OpenAI API key not configured — returning empty response");
            return Optional.empty();
        }

        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.setBearerAuth(apiKey);

            ObjectNode body = objectMapper.createObjectNode();
            body.put("model", MODEL);
            body.put("max_tokens", maxTokens);

            ArrayNode messages = objectMapper.createArrayNode();
            ObjectNode userMessage = objectMapper.createObjectNode();
            userMessage.put("role", "user");
            userMessage.put("content", userPrompt);
            messages.add(userMessage);
            body.set("messages", messages);

            HttpEntity<String> request = new HttpEntity<>(
                    objectMapper.writeValueAsString(body), headers);

            ResponseEntity<JsonNode> response = restTemplate.exchange(
                    OPENAI_API_URL, HttpMethod.POST, request, JsonNode.class);

            if (response.getStatusCode().is2xxSuccessful()
                    && response.getBody() != null) {
                String content = response.getBody()
                        .path("choices").path(0)
                        .path("message").path("content")
                        .asText();
                return Optional.of(content);
            }

        } catch (Exception ex) {
            log.error("OpenAI API call failed: {}", ex.getMessage(), ex);
        }

        return Optional.empty();
    }
}