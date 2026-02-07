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
@Schema(description = "Frequency analytics for a drink type")
public class SimulationFrequencyRow {

    @Schema(description = "Drink type name", example = "Espresso")
    private String drinkType;

    @Schema(description = "Prep time in minutes", example = "2")
    private int prepMinutes;

    @Schema(description = "Expected frequency percentage", example = "20.0")
    private double expectedPercent;

    @Schema(description = "Actual frequency percentage from simulation", example = "19.8")
    private double actualPercent;

    @Schema(description = "Actual count of this drink in simulation", example = "50")
    private int count;

    @Schema(description = "Deviation from expected", example = "-0.2")
    private double deviationPercent;
}
