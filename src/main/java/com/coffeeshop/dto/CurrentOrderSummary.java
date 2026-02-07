package com.coffeeshop.dto;

import com.coffeeshop.enums.DrinkType;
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
@Schema(description = "Summary of the current order for a barista")
public class CurrentOrderSummary {

    @Schema(description = "Order ID", example = "123")
    private String id;

    @Schema(description = "Drink ordered")
    private DrinkType drinkType;

    @Schema(description = "Start time of the order")
    private LocalDateTime startTime;

    @Schema(description = "Customer name")
    private String customerName;
}
