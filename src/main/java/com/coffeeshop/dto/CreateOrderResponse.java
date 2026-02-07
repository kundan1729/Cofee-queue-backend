package com.coffeeshop.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Response payload for creating a new order")
public class CreateOrderResponse {

    @Schema(description = "Unique order ID", example = "123")
    private String id;

    @Schema(description = "Estimated wait time in minutes", example = "7")
    private int estimatedWaitTime;

    @Schema(description = "Reason for elevated priority", example = "GOLD_MEMBER")
    private String priorityReason;
}
