package com.coffeeshop.controller;

import com.coffeeshop.model.Barista;
import com.coffeeshop.model.Order;
import com.coffeeshop.service.BaristaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/baristas")
@RequiredArgsConstructor
@Tag(name = "Barista Management", description = "APIs for viewing baristas and completing orders")
public class BaristaController {

    private final BaristaService baristaService;

    @GetMapping
    @Operation(
            summary = "Get all baristas",
            description = "Returns all 3 baristas with their current status (IDLE/BUSY), "
                        + "current order, and workload counters."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Baristas retrieved successfully",
                    content = @Content(array = @ArraySchema(schema = @Schema(implementation = Barista.class)))
            )
    })
    public ResponseEntity<List<Barista>> getAllBaristas() {
        return ResponseEntity.ok(baristaService.getAllBaristas());
    }

    @PostMapping("/{id}/complete")
    @Operation(
            summary = "Complete current order",
            description = "Marks the barista's current order as COMPLETED, updates fairness counters, "
                        + "resets the barista to IDLE, and auto-assigns the next highest-priority order."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Order completed successfully",
                    content = @Content(schema = @Schema(implementation = Order.class))
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Barista not found or no current order"
            )
    })
    public ResponseEntity<?> completeOrder(
            @Parameter(description = "Barista ID", example = "barista-1")
            @PathVariable String id) {

        Optional<Order> completed = baristaService.completeCurrentOrder(id);

        if (completed.isPresent()) {
            return ResponseEntity.ok(completed.get());
        }

        return ResponseEntity.status(404).body(Map.of(
                "message", "Barista not found or has no current order."
        ));
    }
}
