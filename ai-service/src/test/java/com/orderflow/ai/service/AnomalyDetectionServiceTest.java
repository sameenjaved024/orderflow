package com.orderflow.ai.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.orderflow.ai.config.OpenAiClient;
import com.orderflow.ai.dto.AnomalyAnalysisRequest;
import com.orderflow.ai.dto.AnomalyAnalysisResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.BDDMockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("AnomalyDetectionService")
class AnomalyDetectionServiceTest {

    @Mock
    private OpenAiClient openAiClient;

    private AnomalyDetectionService anomalyDetectionService;

    @BeforeEach
    void setUp() {
        ObjectMapper objectMapper = new ObjectMapper();
        objectMapper.registerModule(new JavaTimeModule());
        anomalyDetectionService =
                new AnomalyDetectionService(openAiClient, objectMapper);
    }

    @Nested
    @DisplayName("analyse")
    class Analyse {

        @Test
        @DisplayName("should return LOW risk when AI responds with low anomaly score")
        void shouldReturnLowRiskForNormalOrder() {
            // GIVEN
            String aiResponse = """
                {
                  "anomalyScore": 0.1,
                  "riskLevel": "LOW",
                  "reason": "Order attributes are within normal parameters"
                }
                """;
            given(openAiClient.complete(anyString(), anyInt()))
                    .willReturn(Optional.of(aiResponse));

            // WHEN
            AnomalyAnalysisResponse result =
                    anomalyDetectionService.analyse(buildRequest());

            // THEN
            assertThat(result.anomalyScore()).isEqualTo(0.1);
            assertThat(result.riskLevel()).isEqualTo("LOW");
            assertThat(result.requiresReview()).isFalse();
            assertThat(result.reason()).isNotBlank();
        }

        @Test
        @DisplayName("should return HIGH risk and flag for review when score exceeds threshold")
        void shouldFlagHighRiskOrderForReview() {
            // GIVEN
            String aiResponse = """
                {
                  "anomalyScore": 0.92,
                  "riskLevel": "HIGH",
                  "reason": "Unusually large quantity for this customer profile"
                }
                """;
            given(openAiClient.complete(anyString(), anyInt()))
                    .willReturn(Optional.of(aiResponse));

            // WHEN
            AnomalyAnalysisResponse result =
                    anomalyDetectionService.analyse(buildRequest());

            // THEN
            assertThat(result.riskLevel()).isEqualTo("HIGH");
            assertThat(result.requiresReview()).isTrue();
            assertThat(result.anomalyScore()).isGreaterThan(0.75);
        }

        @Test
        @DisplayName("should return LOW risk fallback when AI is unavailable")
        void shouldReturnFallbackWhenAiUnavailable() {
            // GIVEN — no API key configured
            given(openAiClient.complete(anyString(), anyInt()))
                    .willReturn(Optional.empty());

            // WHEN
            AnomalyAnalysisResponse result =
                    anomalyDetectionService.analyse(buildRequest());

            // THEN — graceful degradation, never throws
            assertThat(result.riskLevel()).isEqualTo("LOW");
            assertThat(result.requiresReview()).isFalse();
            assertThat(result.reason()).contains("unavailable");
        }

        @Test
        @DisplayName("should handle malformed AI response without throwing")
        void shouldHandleMalformedAiResponse() {
            // GIVEN — AI returns garbage
            given(openAiClient.complete(anyString(), anyInt()))
                    .willReturn(Optional.of("This is not JSON at all!"));

            // WHEN / THEN — must not throw
            assertThatCode(() ->
                    anomalyDetectionService.analyse(buildRequest()))
                    .doesNotThrowAnyException();
        }
    }

    // ── Builder ───────────────────────────────────────────────────

    private AnomalyAnalysisRequest buildRequest() {
        return new AnomalyAnalysisRequest(
                UUID.randomUUID(),
                "cust-001",
                "prod-001",
                2,
                new BigDecimal("49.99"),
                Instant.now()
        );
    }
}