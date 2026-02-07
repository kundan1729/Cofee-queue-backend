package com.coffeeshop.dto;

import com.coffeeshop.enums.AlertSeverity;
import com.coffeeshop.enums.RecommendedAction;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Manager alert response")
public class ManagerAlertResponse {

    @Schema(description = "Shortened order ID tied to the alert", example = "e89a8b")
    private String orderId;

    @Schema(description = "Customer name tied to the order", example = "Alice")
    private String customerName;

    @Schema(description = "Whether the customer is new", example = "true")
    private Boolean isNewCustomer;

    @Schema(description = "Wait time in minutes", example = "12")
    private Integer waitTimeMinutes;

    @Schema(description = "Alert threshold in minutes", example = "10")
    private Integer thresholdMinutes;

    @Schema(description = "Alert severity", example = "WARNING")
    private AlertSeverity severity;

    @Schema(description = "Suggested operator action", example = "EXPEDITE")
    private RecommendedAction recommendedAction;

    @Schema(description = "Fallback message for non-order alerts")
    private String message;
}
