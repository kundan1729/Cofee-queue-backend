package com.coffeeshop.controller;

import com.coffeeshop.model.Alert;
import com.coffeeshop.service.AlertService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/alerts")
@RequiredArgsConstructor
@Tag(name = "Alerts", description = "System alerts for operational issues (long waits, timeouts, overload)")
public class AlertController {

    private final AlertService alertService;

    @GetMapping
    @Operation(
            summary = "Get alerts",
            description = "Returns system alerts ordered by creation time (newest first). "
                        + "Use the 'active' query parameter to filter only unresolved alerts."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Alerts retrieved successfully",
                    content = @Content(array = @ArraySchema(schema = @Schema(implementation = Alert.class)))
            )
    })
    public ResponseEntity<List<Alert>> getAlerts(
            @RequestParam(required = false, defaultValue = "false") boolean active) {
        List<Alert> alerts = active
                ? alertService.getActiveAlerts()
                : alertService.getAllAlerts();
        return ResponseEntity.ok(alerts);
    }
}
