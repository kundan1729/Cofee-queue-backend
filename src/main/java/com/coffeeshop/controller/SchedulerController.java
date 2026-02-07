package com.coffeeshop.controller;

import com.coffeeshop.model.Order;
import com.coffeeshop.service.SchedulerService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/scheduler")
@RequiredArgsConstructor
@Tag(name = "Scheduler", description = "Internal APIs for priority recalculation and order assignment")
public class SchedulerController {

    private final SchedulerService schedulerService;

    @PostMapping("/recalculate")
    @Operation(
            summary = "Recalculate priorities",
            description = "Triggers an immediate recalculation of priority scores for all WAITING orders. "
                        + "Scores are based on wait time (40%), complexity (25%), urgency (25%), and loyalty (10%). "
                        + "Orders waiting > 8 minutes receive an emergency boost."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Priorities recalculated successfully",
                    content = @Content(array = @ArraySchema(schema = @Schema(implementation = Order.class)))
            )
    })
    public ResponseEntity<List<Order>> recalculatePriorities() {
        List<Order> sorted = schedulerService.recalculatePriorities();
        return ResponseEntity.ok(sorted);
    }

    @PostMapping("/assign")
    @Operation(
            summary = "Assign next order",
            description = "Assigns the highest-priority WAITING order to the next available barista. "
                        + "Recalculates priorities first to ensure the assignment is optimal. "
                        + "Returns 200 with the assigned order, or 200 with a message if nothing to assign."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Order assigned or no order/barista available"
            )
    })
    public ResponseEntity<?> assignNextOrder() {
        Optional<Order> assigned = schedulerService.assignNextOrder();

        if (assigned.isPresent()) {
            return ResponseEntity.ok(assigned.get());
        }

        return ResponseEntity.ok(Map.of(
                "message", "No orders to assign or no baristas available."
        ));
    }
}
