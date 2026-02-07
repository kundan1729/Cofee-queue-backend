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
@Schema(description = "Simulation barista-level stats")
public class SimulationBaristaStats {

    @Schema(description = "Average wait time for barista 1", example = "4.7")
    private double b1AvgWaitMinutes;

    @Schema(description = "Average wait time for barista 2", example = "5.0")
    private double b2AvgWaitMinutes;

    @Schema(description = "Average wait time for barista 3", example = "4.8")
    private double b3AvgWaitMinutes;
}
