package com.coffeeshop.service;

import com.coffeeshop.enums.AlertSeverity;
import com.coffeeshop.enums.AlertType;
import com.coffeeshop.enums.CustomerType;
import com.coffeeshop.enums.RecommendedAction;
import com.coffeeshop.model.Alert;
import com.coffeeshop.model.Order;
import com.coffeeshop.repository.AlertRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Alert Service
 * =============
 * Creates and manages system alerts for operational visibility.
 *
 * Alert types:
 *   - LONG_WAIT          : order waiting > 8 minutes (approaching deadline)
 *   - TIMEOUT            : order exceeded 10-minute maximum wait
 *   - ALL_BARISTAS_BUSY  : no baristas available and queue is growing
 *   - QUEUE_OVERLOAD     : queue exceeds safe capacity
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class AlertService {

    private static final int TIMEOUT_THRESHOLD_REGULAR_MINUTES = 10;
    private static final int TIMEOUT_THRESHOLD_NEW_MINUTES = 8;
    private static final int QUEUE_OVERLOAD_THRESHOLD = 10;

    private final AlertRepository alertRepository;

    /**
     * Check a single order and create alerts if thresholds are breached.
     * Prevents duplicate alerts for the same order + type combination.
     */
    public void checkAndCreateAlerts(Order order, long waitMinutes) {
        int thresholdMinutes = getTimeoutThresholdMinutes(order);
        AlertSeverity severity = determineSeverity(waitMinutes, thresholdMinutes);
        if (severity == null) {
            return;
        }

        AlertType type = (severity == AlertSeverity.CRITICAL)
                ? AlertType.TIMEOUT
                : AlertType.LONG_WAIT;

        RecommendedAction recommendedAction = determineRecommendedAction(severity);
        String shortOrderId = shortenOrderId(order.getId());

        createAlertIfNotExists(
                order,
                type,
                severity,
                (int) waitMinutes,
                thresholdMinutes,
                recommendedAction,
                String.format("Order %s wait=%d/%dmin severity=%s action=%s",
                    shortOrderId, waitMinutes, thresholdMinutes, severity, recommendedAction)
        );
    }

    /**
     * Create an alert for all-baristas-busy situation.
     */
    public void createAllBaristasBusyAlert(int queueSize) {
        Alert alert = Alert.builder()
            .type(AlertType.ALL_BARISTAS_BUSY)
            .severity(AlertSeverity.WARNING)
            .recommendedAction(RecommendedAction.NOTIFY_BARISTA)
            .message(String.format("All baristas are busy. %d orders waiting in queue.", queueSize))
            .createdAt(LocalDateTime.now())
            .build();
        alertRepository.save(java.util.Objects.requireNonNull(alert, "alert"));
        log.warn("ALERT [{}]: queueSize={} action={}", alert.getType(), queueSize, alert.getRecommendedAction());
    }

    /**
     * Create a queue overload alert when queue exceeds threshold.
     */
    public void checkQueueOverload(int queueSize) {
        if (queueSize >= QUEUE_OVERLOAD_THRESHOLD) {
                    Alert alert = Alert.builder()
                        .type(AlertType.QUEUE_OVERLOAD)
                        .severity(AlertSeverity.WARNING)
                        .recommendedAction(RecommendedAction.NOTIFY_BARISTA)
                        .message(String.format("Queue overload! %d orders waiting — consider adding more baristas.", queueSize))
                        .createdAt(LocalDateTime.now())
                        .build();
            alertRepository.save(java.util.Objects.requireNonNull(alert, "alert"));
                    log.warn("ALERT [{}]: queueSize={} action={}", alert.getType(), queueSize, alert.getRecommendedAction());
        }
    }

    /**
     * Auto-resolve alerts for an order (e.g., when it gets assigned or completed).
     */
    public void resolveAlertsForOrder(String orderId) {
        List<Alert> allAlerts = alertRepository.findByResolvedFalseOrderByCreatedAtDesc();
        for (Alert alert : allAlerts) {
            if (orderId.equals(alert.getOrderId())) {
                alert.setResolved(true);
                alert.setResolvedAt(LocalDateTime.now());
                alertRepository.save(alert);
                log.info("Resolved alert '{}' for order '{}'.", alert.getType(), orderId);
            }
        }
    }

    /**
     * Get all alerts (active and resolved), newest first.
     */
    public List<Alert> getAllAlerts() {
        return alertRepository.findAllByOrderByCreatedAtDesc();
    }

    /**
     * Get only unresolved (active) alerts.
     */
    public List<Alert> getActiveAlerts() {
        return alertRepository.findByResolvedFalseOrderByCreatedAtDesc();
    }

    /**
     * Count active alerts.
     */
    public long countActiveAlerts() {
        return alertRepository.countByResolvedFalse();
    }

    // ── Private helpers ──

    private void createAlertIfNotExists(
            Order order,
            AlertType type,
            AlertSeverity severity,
            Integer waitTimeMinutes,
            Integer thresholdMinutes,
            RecommendedAction recommendedAction,
            String message) {
        Optional<Alert> existing = alertRepository.findByOrderIdAndTypeAndSeverityAndResolvedFalse(
                order.getId(), type, severity);
        if (existing.isPresent()) {
            return; // don't create duplicate
        }

        Alert alert = Alert.builder()
                .orderId(order.getId())
                .type(type)
                .severity(severity)
                .recommendedAction(recommendedAction)
                .message(message)
                .waitTimeMinutes(waitTimeMinutes)
                .thresholdMinutes(thresholdMinutes)
                .customerName(order.getCustomerName())
                .isNewCustomer(order.getCustomerType() == CustomerType.NEW)
                .createdAt(LocalDateTime.now())
                .build();
        alertRepository.save(java.util.Objects.requireNonNull(alert, "alert"));
        log.warn("ALERT [{}]: order={} wait={}/{}min severity={} action={}",
                type, shortenOrderId(order.getId()), waitTimeMinutes, thresholdMinutes, severity, recommendedAction);
    }

    private AlertSeverity determineSeverity(long waitMinutes, int thresholdMinutes) {
        if (waitMinutes >= thresholdMinutes) {
            return AlertSeverity.CRITICAL;
        }

        double warningThreshold = thresholdMinutes * 0.75;
        double infoThreshold = thresholdMinutes * 0.5;

        if (waitMinutes >= warningThreshold) {
            return AlertSeverity.WARNING;
        }

        if (waitMinutes >= infoThreshold) {
            return AlertSeverity.INFO;
        }

        return null;
    }

    private RecommendedAction determineRecommendedAction(AlertSeverity severity) {
        if (severity == AlertSeverity.INFO) {
            return RecommendedAction.NOTIFY_BARISTA;
        }

        return RecommendedAction.EXPEDITE;
    }

    private int getTimeoutThresholdMinutes(Order order) {
        return order.getCustomerType() == CustomerType.NEW
                ? TIMEOUT_THRESHOLD_NEW_MINUTES
                : TIMEOUT_THRESHOLD_REGULAR_MINUTES;
    }

    private String shortenOrderId(String orderId) {
        if (orderId == null) {
            return null;
        }

        int length = orderId.length();
        int keep = Math.min(6, length);
        return orderId.substring(length - keep);
    }
}
