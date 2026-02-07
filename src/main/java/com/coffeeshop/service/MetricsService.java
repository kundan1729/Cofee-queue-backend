package com.coffeeshop.service;

import com.coffeeshop.enums.OrderStatus;
import com.coffeeshop.model.Metrics;
import com.coffeeshop.model.Order;
import com.coffeeshop.repository.BaristaRepository;
import com.coffeeshop.repository.MetricsRepository;
import com.coffeeshop.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Metrics Service
 * ===============
 * Collects and exposes real-time operational metrics for the coffee shop.
 *
 * Metrics collected:
 *   - Total orders received / completed
 *   - Average wait time (order creation → started)
 *   - Maximum wait time
 *   - Timeout rate (orders exceeding 10-minute wait)
 *   - Current queue size & available baristas
 *
 * Metrics are recalculated every 30 seconds and persisted as a single
 * "current snapshot" document in MongoDB.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class MetricsService {

    private static final String METRICS_SINGLETON_ID = "current-metrics";
    private static final int TIMEOUT_THRESHOLD_MINUTES = 10;

    private final OrderRepository orderRepository;
    private final BaristaRepository baristaRepository;
    private final MetricsRepository metricsRepository;
    private final AlertService alertService;

    /**
     * Recalculate all metrics from order data.
     * Called every 30 seconds and on-demand via the API.
     */
    @Scheduled(fixedRate = 30_000)
    public Metrics recalculateMetrics() {
        LocalDateTime now = LocalDateTime.now();

        long totalReceived = orderRepository.count();
        List<Order> completedOrders = orderRepository.findByStatus(OrderStatus.COMPLETED);
        List<Order> waitingOrders = orderRepository.findByStatus(OrderStatus.WAITING);
        int totalCompleted = completedOrders.size();

        // ── Calculate wait times from completed + in-progress orders ──
        List<Order> ordersWithStart = orderRepository.findByStatus(OrderStatus.COMPLETED);
        ordersWithStart.addAll(orderRepository.findByStatus(OrderStatus.IN_PROGRESS));

        double avgWait = 0.0;
        double maxWait = 0.0;
        int timedOut = 0;

        if (!ordersWithStart.isEmpty()) {
            double totalWait = 0;
            for (Order order : ordersWithStart) {
                double waitMinutes = calculateWaitMinutes(order);
                totalWait += waitMinutes;
                maxWait = Math.max(maxWait, waitMinutes);
                if (waitMinutes >= TIMEOUT_THRESHOLD_MINUTES) {
                    timedOut++;
                }
            }
            avgWait = totalWait / ordersWithStart.size();
        }

        // Also check currently WAITING orders for timeout tracking
        for (Order order : waitingOrders) {
            double waitMinutes = Duration.between(order.getCreatedAt(), now).toMinutes();
            maxWait = Math.max(maxWait, waitMinutes);
            if (waitMinutes >= TIMEOUT_THRESHOLD_MINUTES) {
                timedOut++;
            }
        }

        double timeoutRate = totalReceived > 0
                ? (double) timedOut / totalReceived * 100.0
                : 0.0;

        // ── Build & persist snapshot ──
        Metrics metrics = Metrics.builder()
                .id(METRICS_SINGLETON_ID)
                .totalOrdersReceived((int) totalReceived)
                .totalOrdersCompleted(totalCompleted)
                .averageWaitTimeMinutes(round(avgWait))
                .maxWaitTimeMinutes(round(maxWait))
                .averagePrepTimeMinutes(round(calculateAveragePrepTime(completedOrders)))
                .timedOutOrders(timedOut)
                .timeoutRatePercent(round(timeoutRate))
                .currentQueueSize(waitingOrders.size())
                .availableBaristas((int) baristaRepository.countByAvailableTrue())
                .activeAlerts((int) alertService.countActiveAlerts())
                .lastUpdated(now)
                .build();

        metricsRepository.save(java.util.Objects.requireNonNull(metrics, "metrics"));

        log.info("Metrics updated — orders: {}/{} completed, avgWait: {}min, maxWait: {}min, timeoutRate: {}%, queue: {}",
                totalCompleted, totalReceived,
                metrics.getAverageWaitTimeMinutes(),
                metrics.getMaxWaitTimeMinutes(),
                metrics.getTimeoutRatePercent(),
                metrics.getCurrentQueueSize());

        return metrics;
    }

    /**
     * Get the current metrics snapshot (from DB, or recalculate if missing).
     */
    public Metrics getCurrentMetrics() {
        return metricsRepository.findById(METRICS_SINGLETON_ID)
                .orElseGet(this::recalculateMetrics);
    }

    // ── Private helpers ──

    /**
     * Calculate wait time for an order:
     *   - If started: createdAt → startedAt
     *   - If only completed: createdAt → completedAt (fallback)
     */
    private double calculateWaitMinutes(Order order) {
        if (order.getStartedAt() != null) {
            return Duration.between(order.getCreatedAt(), order.getStartedAt()).toSeconds() / 60.0;
        }
        if (order.getCompletedAt() != null) {
            return Duration.between(order.getCreatedAt(), order.getCompletedAt()).toSeconds() / 60.0;
        }
        return 0.0;
    }

    private double calculateAveragePrepTime(List<Order> completedOrders) {
        if (completedOrders.isEmpty()) return 0.0;
        return completedOrders.stream()
                .mapToInt(Order::getEstimatedPrepTimeMinutes)
                .average()
                .orElse(0.0);
    }

    private double round(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}
