package com.coffeeshop.controller;

import com.coffeeshop.model.Metrics;
import com.coffeeshop.service.MetricsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/metrics")
@RequiredArgsConstructor
@Tag(name = "Metrics", description = "Real-time operational metrics for the coffee shop")
public class MetricsController {

    private final MetricsService metricsService;

    @GetMapping
    @Operation(
            summary = "Get current metrics",
            description = "Returns a real-time snapshot of operational metrics including "
                        + "average/max wait times, timeout rate, queue size, and barista availability. "
                        + "Metrics are recalculated every 30 seconds automatically."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Metrics snapshot retrieved successfully",
                    content = @Content(schema = @Schema(implementation = Metrics.class))
            )
    })
    public ResponseEntity<Metrics> getMetrics() {
        return ResponseEntity.ok(metricsService.getCurrentMetrics());
    }
}
