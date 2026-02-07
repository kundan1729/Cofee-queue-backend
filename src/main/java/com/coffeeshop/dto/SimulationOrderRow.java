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
@Schema(description = "Simulation order row")
public class SimulationOrderRow {

    @Schema(description = "Arrival time in minutes since 7:00 AM", example = "12.5")
    private double arrivalMinutes;

    @Schema(description = "Drink type", example = "ESPRESSO")
    private String drinkType;

    @Schema(description = "Customer type", example = "NEW")
    private String customerType;

    @Schema(description = "Loyalty type", example = "GOLD")
    private String loyaltyType;

    @Schema(description = "Wait time in minutes", example = "4.2")
    private double waitMinutes;

    @Schema(description = "Assigned barista", example = "B1")
    private String assignedBarista;

    @Schema(description = "Order status", example = "COMPLETED")
    private String status;
}
