package com.coffeeshop.dto;

import com.coffeeshop.enums.*;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Response payload representing a coffee order")
public class OrderResponse {

    @Schema(description = "Unique order ID", example = "661a1f2e4b0e8a001f2c3d4e")
    private String id;

    @Schema(description = "Customer name", example = "Alice")
    private String customerName;

    @Schema(description = "Drink ordered")
    private DrinkType drinkType;

    @Schema(description = "Customer type")
    private CustomerType customerType;

    @Schema(description = "Loyalty tier")
    private LoyaltyType loyaltyType;

    @Schema(description = "Current order status")
    private OrderStatus status;

    @Schema(description = "Estimated preparation time in minutes", example = "4")
    private int estimatedPrepTimeMinutes;

    @Schema(description = "Estimated wait time in minutes (includes queue)", example = "12")
    private int estimatedWaitTimeMinutes;

    @Schema(description = "Timestamp when the order was placed")
    private LocalDateTime createdAt;

    @Schema(description = "Position in the queue (1-based)", example = "3")
    private int queuePosition;
}
