package com.orderflow.ai.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Request DTO for AI anomaly analysis.
 * Validated before reaching the service layer.
 */
public record AnomalyAnalysisRequest(

        @NotNull(message = "orderId is required")
        UUID orderId,

        @NotBlank(message = "customerId is required")
        String customerId,

        @NotBlank(message = "productId is required")
        String productId,

        @NotNull(message = "quantity is required")
        @Min(value = 1, message = "quantity must be at least 1")
        Integer quantity,

        @NotNull(message = "totalAmount is required")
        @DecimalMin(value = "0.01", message = "totalAmount must be greater than zero")
        BigDecimal totalAmount,

        Instant createdAt
) {}