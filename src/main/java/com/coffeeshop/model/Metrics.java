package com.coffeeshop.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Metrics {

    private String id;

    @Builder.Default
    private int totalOrdersReceived = 0;

    @Builder.Default
    private int totalOrdersCompleted = 0;

    @Builder.Default
    private double averageWaitTimeMinutes = 0.0;

    @Builder.Default
    private double maxWaitTimeMinutes = 0.0;

    @Builder.Default
    private double averagePrepTimeMinutes = 0.0;

    /** Orders that exceeded the 10-minute wait threshold */
    @Builder.Default
    private int timedOutOrders = 0;

    /** Timeout rate as percentage (0.0 – 100.0) */
    @Builder.Default
    private double timeoutRatePercent = 0.0;

    private int currentQueueSize;

    private int availableBaristas;

    @Builder.Default
    private int activeAlerts = 0;

    @Builder.Default
    private LocalDateTime lastUpdated = LocalDateTime.now();
}
