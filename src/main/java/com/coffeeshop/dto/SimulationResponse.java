package com.coffeeshop.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Simulation response payload")
public class SimulationResponse {

    @Schema(description = "Summary metrics")
    private SimulationSummary summary;

    @Schema(description = "Barista-level stats")
    private SimulationBaristaStats baristas;

    @Schema(description = "Time-slot stats")
    private List<SimulationSlotStats> slots;

    @Schema(description = "All simulated orders")
    private List<SimulationOrderRow> orders;

    @Schema(description = "Drink frequency analytics")
    private List<SimulationFrequencyRow> frequencyAnalytics;
}
