package com.coffeeshop.dto;

import com.coffeeshop.enums.CustomerType;
import com.coffeeshop.enums.DrinkType;
import com.coffeeshop.enums.LoyaltyType;
import com.coffeeshop.enums.OrderStatus;
import com.fasterxml.jackson.annotation.JsonProperty;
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
@Schema(description = "Queue item response payload")
public class QueueOrderResponse {

    @Schema(description = "Unique order ID", example = "123")
    private String id;

    @Schema(description = "Drink ordered")
    private DrinkType drinkType;

    @Schema(description = "Customer type")
    private CustomerType customerType;

    @Schema(description = "Loyalty tier")
    private LoyaltyType loyaltyStatus;

    @JsonProperty("isEmergency")
    @Schema(description = "Whether the order is in an emergency state", example = "false")
    private boolean isEmergency;

    @Schema(description = "Timestamp when the order was placed")
    private LocalDateTime createdAt;

    @Schema(description = "Estimated wait time in minutes", example = "7")
    private int estimatedWaitTime;

    @Schema(description = "Order status", example = "WAITING")
    private OrderStatus status;
}
