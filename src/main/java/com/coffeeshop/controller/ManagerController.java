package com.coffeeshop.controller;

import com.coffeeshop.dto.ManagerAlertResponse;
import com.coffeeshop.dto.ManagerMetricsResponse;
import com.coffeeshop.dto.SimulationRequest;
import com.coffeeshop.dto.SimulationResponse;
import com.coffeeshop.model.Alert;
import com.coffeeshop.service.AlertService;
import com.coffeeshop.service.MetricsService;
import com.coffeeshop.service.SimulationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/manager")
@RequiredArgsConstructor
@Tag(name = "Manager", description = "Manager metrics and alerts")
public class ManagerController {

    private final MetricsService metricsService;
    private final AlertService alertService;
    private final SimulationService simulationService;

    @GetMapping("/metrics")
    @Operation(summary = "Get manager metrics")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Metrics retrieved successfully")
    })
    public ResponseEntity<ManagerMetricsResponse> getMetrics() {
        var metrics = metricsService.getCurrentMetrics();
        ManagerMetricsResponse response = ManagerMetricsResponse.builder()
                .averageWaitTime(metrics.getAverageWaitTimeMinutes())
                .maxWaitTime(metrics.getMaxWaitTimeMinutes())
                .timeoutRate(metrics.getTimeoutRatePercent())
                .build();
        return ResponseEntity.ok(response);
    }

    @GetMapping("/alerts")
    @Operation(summary = "Get manager alerts")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Alerts retrieved successfully")
    })
    public ResponseEntity<List<ManagerAlertResponse>> getAlerts() {
        List<Alert> alerts = alertService.getAllAlerts();
        List<ManagerAlertResponse> response = alerts.stream()
                .map(alert -> ManagerAlertResponse.builder()
                        .orderId(shortenOrderId(alert.getOrderId()))
                        .customerName(alert.getCustomerName())
                        .isNewCustomer(alert.getIsNewCustomer())
                        .waitTimeMinutes(alert.getWaitTimeMinutes())
                        .thresholdMinutes(alert.getThresholdMinutes())
                        .severity(alert.getSeverity())
                        .recommendedAction(alert.getRecommendedAction())
                        .message(alert.getMessage())
                        .build())
                .collect(Collectors.toList());
        return ResponseEntity.ok(response);
    }

    @PostMapping("/simulation")
    @Operation(summary = "Run simulation")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Simulation completed")
    })
    public ResponseEntity<SimulationResponse> runSimulation(@RequestBody SimulationRequest request) {
        SimulationResponse response = simulationService.runSimulation(request);
        return ResponseEntity.ok(response);
    }

    private String shortenOrderId(String orderId) {
        if (orderId == null) {
            return null;
        }

        int length = orderId.length();
        int keep = Math.min(6, length);
        return orderId.substring(length - keep);
    }
}
