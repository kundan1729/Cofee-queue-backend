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
@Schema(description = "Simulation summary metrics")
public class SimulationSummary {

    @Schema(description = "Total orders simulated", example = "200")
    private int totalOrders;

    @Schema(description = "Orders abandoned (waited > 10 min)", example = "3")
    private int abandonedOrders;

    @Schema(description = "Average wait time in minutes", example = "4.8")
    private double avgWaitMinutes;

    @Schema(description = "Maximum wait time in minutes", example = "9.7")
    private double maxWaitMinutes;

    @Schema(description = "Timeout rate percentage", example = "2.3")
    private double timeoutRatePercent;

    @Schema(description = "Fairness violations count", example = "21")
    private int fairnessViolations;

    @Schema(description = "Complaint count", example = "6")
    private int complaints;

    @Schema(description = "Overall utilization percentage", example = "92")
    private double utilizationPercent;
}
