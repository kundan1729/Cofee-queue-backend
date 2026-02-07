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
@Schema(description = "Manager metrics response")
public class ManagerMetricsResponse {

    @Schema(description = "Average wait time in minutes", example = "6")
    private double averageWaitTime;

    @Schema(description = "Maximum wait time in minutes", example = "18")
    private double maxWaitTime;

    @Schema(description = "Timeout rate as a percentage", example = "2.5")
    private double timeoutRate;
}
