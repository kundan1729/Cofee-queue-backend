package com.coffeeshop.model;

import com.coffeeshop.enums.BaristaStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Barista {

    private String id;

    private String name;

    @Builder.Default
    private BaristaStatus status = BaristaStatus.IDLE;

    @Builder.Default
    private boolean available = true;

    private String currentOrderId;

    /** Total orders completed since startup — used for workload balancing */
    @Builder.Default
    private int totalOrdersCompleted = 0;

    /** Running count of orders currently being processed in this session */
    @Builder.Default
    private int workloadCounter = 0;
}
