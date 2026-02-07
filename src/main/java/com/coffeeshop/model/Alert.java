package com.coffeeshop.model;

import com.coffeeshop.enums.AlertSeverity;
import com.coffeeshop.enums.AlertType;
import com.coffeeshop.enums.RecommendedAction;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Alert {

    private String id;

    private String message;

    private AlertType type;

    private AlertSeverity severity;

    private RecommendedAction recommendedAction;

    /** The order that triggered this alert (if applicable) */
    private String orderId;

    private String customerName;

    private Boolean isNewCustomer;

    /** Wait time in minutes at the moment the alert was created (if applicable) */
    private Integer waitTimeMinutes;

    private Integer thresholdMinutes;

    @Builder.Default
    private boolean resolved = false;

    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();

    private LocalDateTime resolvedAt;
}
