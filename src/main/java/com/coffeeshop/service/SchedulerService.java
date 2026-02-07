package com.coffeeshop.service;

import com.coffeeshop.engine.PriorityScoringEngine;
import com.coffeeshop.enums.BaristaStatus;
import com.coffeeshop.enums.CustomerType;
import com.coffeeshop.enums.OrderStatus;
import com.coffeeshop.model.Barista;
import com.coffeeshop.model.Order;
import com.coffeeshop.repository.BaristaRepository;
import com.coffeeshop.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Scheduler Service
 * =================
 * Manages the dynamic priority queue for coffee orders with 3 baristas.
 *
 * Responsibilities:
 *   1. Recalculate priority scores for all WAITING orders (every 30 seconds)
 *   2. Assign highest-priority orders to ALL available baristas (not just one)
 *   3. Workload balancing: overloaded baristas prefer short orders
 *   4. Emergency override: orders near max-wait are force-assigned first
 *   5. Generate alerts for orders approaching/exceeding deadlines
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class SchedulerService {

    /** Threshold: a barista with this many more completions than the least-loaded is "overloaded" */
    private static final int OVERLOAD_THRESHOLD = 2;

    /** Short drink prep time threshold (minutes) for overloaded baristas */
    private static final int SHORT_DRINK_THRESHOLD = 3;

    private final OrderRepository orderRepository;
    private final BaristaRepository baristaRepository;
    private final PriorityScoringEngine scoringEngine;
    private final AlertService alertService;

    // ══════════════════════════════════════════════════════════════════
    //  Scheduled cycle — runs every 30 seconds
    // ══════════════════════════════════════════════════════════════════

    /**
     * Full scheduler cycle: recalculate all priorities, then assign
     * waiting orders to every available barista.
     */
    @Scheduled(fixedRate = 30_000)
    public void schedulerCycle() {
        recalculatePriorities();
        assignAllAvailableBaristas();
    }

    // ══════════════════════════════════════════════════════════════════
    //  Priority recalculation
    // ══════════════════════════════════════════════════════════════════

    /**
     * Recalculate scores for ALL waiting orders.
     * Also fires alert checks and persists updated scores.
     */
    public List<Order> recalculatePriorities() {
        List<Order> waitingOrders = orderRepository.findByStatusOrderByCreatedAtAsc(OrderStatus.WAITING);

        if (waitingOrders.isEmpty()) {
            log.debug("Scheduler: no waiting orders.");
            return Collections.emptyList();
        }

        LocalDateTime now = LocalDateTime.now();
        int queueSize = waitingOrders.size();

        log.info("═══ Priority recalculation ═══ {} orders in queue", queueSize);

        for (Order order : waitingOrders) {
            int oldScore = order.getPriority();
            int newScore = scoringEngine.calculateScore(order, now);
            order.setPriority(newScore);

            long waitMinutes = Duration.between(order.getCreatedAt(), now).toMinutes();

            if (oldScore != newScore) {
                log.debug("  [{}] '{}' — {} | wait={}min | skips={} | score: {} → {}",
                        order.getDrinkType(), order.getCustomerName(),
                        order.getLoyaltyType(), waitMinutes,
                        order.getTimesSkipped(), oldScore, newScore);
            }

            alertService.checkAndCreateAlerts(order, waitMinutes);
        }

        orderRepository.saveAll(waitingOrders);

        alertService.checkQueueOverload(queueSize);

        long availableCount = baristaRepository.countByAvailableTrue();
        if (availableCount == 0 && queueSize > 0) {
            alertService.createAllBaristasBusyAlert(queueSize);
        }

        // Return sorted by priority descending (highest first)
        waitingOrders.sort(Comparator.comparingInt(Order::getPriority).reversed());

        if (!waitingOrders.isEmpty()) {
            log.info("═══ Recalculation done ═══ Top: '{}' (score={}) | Bottom: '{}' (score={})",
                    waitingOrders.get(0).getCustomerName(), waitingOrders.get(0).getPriority(),
                    waitingOrders.get(waitingOrders.size() - 1).getCustomerName(),
                    waitingOrders.get(waitingOrders.size() - 1).getPriority());
        }

        return waitingOrders;
    }

    // ══════════════════════════════════════════════════════════════════
    //  Assignment — multi-barista
    // ══════════════════════════════════════════════════════════════════

    /**
     * Assign waiting orders to ALL available baristas (up to 3).
     * Loops until no more free baristas or no more waiting orders.
     *
     * @return number of orders assigned in this batch
     */
    public int assignAllAvailableBaristas() {
        int totalAssigned = 0;
        while (true) {
            Optional<Order> assigned = doAssignNext();
            if (assigned.isEmpty()) break;
            totalAssigned++;
        }
        if (totalAssigned > 0) {
            log.info("Batch assignment complete: {} order(s) assigned to baristas.", totalAssigned);
        }
        return totalAssigned;
    }

    /**
     * On-demand: recalculate priorities then assign ONE order to ONE barista.
     * (Used by the /api/scheduler/assign endpoint)
     */
    public Optional<Order> assignNextOrder() {
        recalculatePriorities();
        return doAssignNext();
    }

    /**
     * Internal: assign the single highest-priority WAITING order to the
     * best available barista. Does NOT recalculate priorities — assumes
     * scores are already fresh from prior calls.
     *
     * Selection logic:
     *   1. If any order is past its max-wait deadline → force-assign (emergency)
     *   2. If the chosen barista is overloaded → prefer a short drink
     *   3. Otherwise → assign the globally highest-priority order
     */
    private Optional<Order> doAssignNext() {
        List<Order> waitingOrders = orderRepository.findByStatusOrderByCreatedAtAsc(OrderStatus.WAITING);
        if (waitingOrders.isEmpty()) {
            return Optional.empty();
        }

        // Sort by priority descending
        waitingOrders.sort(Comparator.comparingInt(Order::getPriority).reversed());

        // Find available baristas, sorted by workload (least loaded first)
        List<Barista> availableBaristas = baristaRepository.findByAvailableTrue()
                .stream()
                .sorted(Comparator.comparingInt(Barista::getWorkloadCounter))
                .collect(Collectors.toList());

        if (availableBaristas.isEmpty()) {
            return Optional.empty();
        }

        // Pick the least-loaded barista
        Barista barista = availableBaristas.get(0);

        // Emergency override: any order hitting its max-wait?
        LocalDateTime now = LocalDateTime.now();
        Order selectedOrder = selectUrgentOrderIfAny(waitingOrders, now);

        if (selectedOrder == null) {
            // Workload-aware selection
            selectedOrder = selectOrderForBarista(barista, waitingOrders, availableBaristas);
        }

        // ── Assign order to barista ──
        selectedOrder.setStatus(OrderStatus.IN_PROGRESS);
        selectedOrder.setAssignedBaristaId(barista.getId());
        selectedOrder.setStartedAt(now);
        orderRepository.save(selectedOrder);

        barista.setStatus(BaristaStatus.BUSY);
        barista.setAvailable(false);
        barista.setCurrentOrderId(selectedOrder.getId());
        baristaRepository.save(barista);

        alertService.resolveAlertsForOrder(selectedOrder.getId());

        log.info("✓ ASSIGNED: '{}' [{}] (score={}, prep={}min) → barista '{}' (workload={})",
                selectedOrder.getCustomerName(),
                selectedOrder.getDrinkType(),
                selectedOrder.getPriority(),
                selectedOrder.getEstimatedPrepTimeMinutes(),
                barista.getName(),
                barista.getWorkloadCounter());

        return Optional.of(selectedOrder);
    }

    // ══════════════════════════════════════════════════════════════════
    //  Order selection helpers
    // ══════════════════════════════════════════════════════════════════

    /**
     * Workload-aware order selection.
     * ─────────────────────────────────
     * If the barista is overloaded (completed significantly more orders
     * than the least-loaded barista), prefer a short drink so they finish
     * quickly and the workload rebalances.
     */
    private Order selectOrderForBarista(Barista barista, List<Order> sortedOrders,
                                        List<Barista> allAvailable) {
        int minWorkload = allAvailable.stream()
                .mapToInt(Barista::getWorkloadCounter)
                .min()
                .orElse(0);

        boolean isOverloaded = (barista.getWorkloadCounter() - minWorkload) >= OVERLOAD_THRESHOLD;

        if (isOverloaded) {
            Optional<Order> shortDrink = sortedOrders.stream()
                    .filter(o -> o.getEstimatedPrepTimeMinutes() <= SHORT_DRINK_THRESHOLD)
                    .findFirst();

            if (shortDrink.isPresent()) {
                log.info("  Barista '{}' overloaded (workload={}) → assigning short drink '{}'",
                        barista.getName(), barista.getWorkloadCounter(),
                        shortDrink.get().getDrinkType());
                return shortDrink.get();
            }
        }

        // Default: highest priority order
        return sortedOrders.get(0);
    }

    /**
     * Emergency override: if any order has been waiting past its customer-type
     * max-wait threshold, force-assign it before normal priority selection.
     */
    private Order selectUrgentOrderIfAny(List<Order> sortedOrders, LocalDateTime now) {
        return sortedOrders.stream()
                .filter(order -> Duration.between(order.getCreatedAt(), now).toMinutes()
                        >= getMaxAcceptableWaitMinutes(order))
                .findFirst()
                .orElse(null);
    }

    private int getMaxAcceptableWaitMinutes(Order order) {
        return order.getCustomerType() == CustomerType.NEW ? 8 : 10;
    }

    /**
     * Get the current priority-sorted queue snapshot (read-only).
     */
    public List<Order> getPrioritySortedQueue() {
        return orderRepository.findByStatusOrderByCreatedAtAsc(OrderStatus.WAITING)
                .stream()
                .sorted(Comparator.comparingInt(Order::getPriority).reversed())
                .collect(Collectors.toList());
    }
}
