package com.orderflow.ai.controller;

import com.orderflow.ai.dto.AnomalyAnalysisRequest;
import com.orderflow.ai.dto.AnomalyAnalysisResponse;
import com.orderflow.ai.service.AnomalyDetectionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * REST controller for AI anomaly detection.
 *
 * Single endpoint — POST /api/v1/ai/analyse
 * Accepts order details and returns risk assessment.
 *
 * Kept deliberately simple — one responsibility,
 * one endpoint, delegates everything to the service.
 */
@RestController
@RequestMapping("/api/v1/ai")
@RequiredArgsConstructor
@Slf4j
public class AnomalyDetectionController {

    private final AnomalyDetectionService anomalyDetectionService;

    @PostMapping("/analyse")
    public ResponseEntity<AnomalyAnalysisResponse> analyseOrder(
            @Valid @RequestBody AnomalyAnalysisRequest request) {

        log.info("POST /api/v1/ai/analyse - orderId={}", request.orderId());
        AnomalyAnalysisResponse response =
                anomalyDetectionService.analyse(request);
        return ResponseEntity.ok(response);
    }
}