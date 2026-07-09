package com.orderflow.ai.dto;

import java.util.UUID;

/**
 * Response from AI anomaly analysis.
 *
 * requiresReview is derived automatically:
 * true when riskLevel is HIGH or anomalyScore exceeds 0.75.
 * This prevents the caller from having to implement that logic.
 */
public record AnomalyAnalysisResponse(
        UUID    orderId,
        double  anomalyScore,
        String  riskLevel,
        String  reason,
        boolean requiresReview
) {
    public static AnomalyAnalysisResponse of(
            UUID orderId,
            double anomalyScore,
            String riskLevel,
            String reason) {
        boolean requiresReview =
                "HIGH".equalsIgnoreCase(riskLevel) || anomalyScore > 0.75;
        return new AnomalyAnalysisResponse(
                orderId, anomalyScore, riskLevel, reason, requiresReview);
    }
}