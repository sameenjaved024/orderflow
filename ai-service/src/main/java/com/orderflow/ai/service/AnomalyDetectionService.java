package com.orderflow.ai.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.orderflow.ai.config.OpenAiClient;
import com.orderflow.ai.dto.AnomalyAnalysisRequest;
import com.orderflow.ai.dto.AnomalyAnalysisResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * Analyses orders for anomalies using GPT-4o-mini.
 *
 * Design decisions:
 *
 * GPT-4o-mini chosen over GPT-4o:
 * 15x cheaper, sufficient for classification tasks.
 * Anomaly detection is a pattern-matching task not a reasoning task.
 *
 * Structured JSON prompt:
 * The prompt explicitly instructs the model to return only JSON.
 * This prevents free-text responses that break parsing.
 *
 * Fallback response:
 * If OpenAI is unavailable or returns garbage, the service returns
 * LOW risk instead of throwing. AI failure never blocks order processing.
 *
 * Async-friendly:
 * This service is designed to be called from a @Async method in production
 * so it never blocks the order creation request path.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class AnomalyDetectionService {

    private final OpenAiClient  openAiClient;
    private final ObjectMapper  objectMapper;

    public AnomalyAnalysisResponse analyse(AnomalyAnalysisRequest request) {
        log.info("Running anomaly analysis for orderId={}", request.orderId());

        String prompt = buildPrompt(request);

        return openAiClient.complete(prompt, 200)
                .map(responseText -> parseResponse(request, responseText))
                .orElseGet(() -> {
                    log.warn("AI unavailable for orderId={} — using fallback",
                            request.orderId());
                    return AnomalyAnalysisResponse.of(
                            request.orderId(), 0.0, "LOW",
                            "AI analysis unavailable — defaulting to LOW risk");
                });
    }

    // ── Private helpers ──────────────────────────────────────────

    private String buildPrompt(AnomalyAnalysisRequest request) {
        return """
            You are a fraud detection system for an e-commerce order pipeline.
            Analyse the following order and return ONLY a JSON object.
            No explanation, no markdown, no code fences.

            Order details:
            - Order ID:     %s
            - Customer ID:  %s
            - Product ID:   %s
            - Quantity:     %d
            - Total Amount: %s
            - Created At:   %s

            Return exactly this JSON structure:
            {
              "anomalyScore": <number between 0.0 and 1.0>,
              "riskLevel": "<LOW | MEDIUM | HIGH>",
              "reason": "<one sentence explanation>"
            }
            """.formatted(
                request.orderId(),
                request.customerId(),
                request.productId(),
                request.quantity(),
                request.totalAmount(),
                request.createdAt()
        );
    }

    private AnomalyAnalysisResponse parseResponse(
            AnomalyAnalysisRequest request, String rawJson) {
        try {
            // Strip markdown fences if model wraps response anyway
            String cleanJson = rawJson
                    .replaceAll("```json", "")
                    .replaceAll("```", "")
                    .trim();

            JsonNode node       = objectMapper.readTree(cleanJson);
            double anomalyScore = node.path("anomalyScore").asDouble(0.0);
            String riskLevel    = node.path("riskLevel").asText("LOW");
            String reason       = node.path("reason").asText("No reason provided");

            log.info("Anomaly analysis complete: orderId={}, score={}, risk={}",
                    request.orderId(), anomalyScore, riskLevel);

            return AnomalyAnalysisResponse.of(
                    request.orderId(), anomalyScore, riskLevel, reason);

        } catch (Exception ex) {
            log.error("Failed to parse AI response for orderId={}: {}",
                    request.orderId(), ex.getMessage());
            return AnomalyAnalysisResponse.of(
                    request.orderId(), 0.0, "LOW",
                    "Failed to parse AI response — defaulting to LOW risk");
        }
    }
}