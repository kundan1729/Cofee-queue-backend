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
@Schema(description = "Current barista status response")
public class BaristaStatusResponse {

    @Schema(description = "Barista ID", example = "barista-1")
    private String baristaId;

    @Schema(description = "Barista name", example = "Alex")
    private String baristaName;

    @Schema(description = "Barista status", example = "BUSY")
    private String status;

    @Schema(description = "Current order summary")
    private CurrentOrderSummary currentOrder;

    @Schema(description = "Total orders completed")
    private int totalOrdersCompleted;

    @Schema(description = "Current workload counter")
    private int workloadCounter;
}
