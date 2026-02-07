package com.coffeeshop.model;

import com.coffeeshop.enums.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Order {

    private String id;

    private String customerName;

    private DrinkType drinkType;

    private CustomerType customerType;

    private LoyaltyType loyaltyType;

    @Builder.Default
    private OrderStatus status = OrderStatus.WAITING;

    private int priority;

    private String assignedBaristaId;

    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();

    private LocalDateTime startedAt;

    private LocalDateTime completedAt;

    private int estimatedPrepTimeMinutes;

    // ── Fairness tracking ──

    /** Number of times later-arriving orders were served before this one */
    @Builder.Default
    private int timesSkipped = 0;

    /** Arrival sequence number (monotonically increasing) for skip detection */
    private long arrivalSequence;
}
