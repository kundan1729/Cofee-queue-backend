package com.coffeeshop.controller;

import com.coffeeshop.dto.CreateOrderResponse;
import com.coffeeshop.dto.OrderRequest;
import com.coffeeshop.dto.QueueOrderResponse;
import com.coffeeshop.service.OrderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
@Tag(name = "Order Management", description = "APIs for creating and querying coffee orders")
public class OrderController {

    private final OrderService orderService;

    @PostMapping
    @Operation(
            summary = "Create a new order",
            description = "Places a new coffee order. The order is stored with status WAITING and an estimated wait time is returned."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "201",
                    description = "Order created successfully",
                    content = @Content(schema = @Schema(implementation = CreateOrderResponse.class))
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Invalid request payload"
            )
    })
        public ResponseEntity<CreateOrderResponse> createOrder(@Valid @RequestBody OrderRequest request) {
                CreateOrderResponse response = orderService.createOrder(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/queue")
    @Operation(
            summary = "Get waiting orders queue",
            description = "Returns all orders with status WAITING, ordered by arrival time. Includes queue position and estimated wait time."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Waiting orders retrieved successfully",
                    content = @Content(array = @ArraySchema(schema = @Schema(implementation = QueueOrderResponse.class)))
            )
    })
        public ResponseEntity<List<QueueOrderResponse>> getWaitingOrders() {
                List<QueueOrderResponse> queue = orderService.getWaitingOrders();
        return ResponseEntity.ok(queue);
    }
}
