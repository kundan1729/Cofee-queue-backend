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
@Schema(description = "Simulation time-slot metrics")
public class SimulationSlotStats {

    @Schema(description = "Time slot label", example = "7:00-7:30 AM")
    private String timeSlot;

    @Schema(description = "Orders arrived in slot", example = "42")
    private int arrived;

    @Schema(description = "Orders completed in slot", example = "38")
    private int completed;

    @Schema(description = "Average wait time in minutes", example = "2.3")
    private double avgWaitMinutes;

    @Schema(description = "Maximum wait time in minutes", example = "5.8")
    private double maxWaitMinutes;

    @Schema(description = "Timeout rate percentage", example = "0.5")
    private double timeoutRatePercent;

    @Schema(description = "Fairness violations count", example = "2")
    private int fairnessViolations;

    @Schema(description = "Utilization percentage", example = "68")
    private double utilizationPercent;
}
