package com.coffeeshop.service;

import com.coffeeshop.enums.BaristaStatus;
import com.coffeeshop.enums.OrderStatus;
import com.coffeeshop.model.Barista;
import com.coffeeshop.model.Order;
import com.coffeeshop.repository.BaristaRepository;
import com.coffeeshop.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Barista Service
 * ===============
 * Manages barista state, order completion, and triggers auto-assignment
 * when a barista becomes free.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class BaristaService {

    private final BaristaRepository baristaRepository;
    private final OrderRepository orderRepository;
    private final SchedulerService schedulerService;
    private final AlertService alertService;

    /**
     * Retrieve all baristas with their current state.
     */
    public List<Barista> getAllBaristas() {
        return baristaRepository.findAll();
    }

    /**
     * Find any busy barista with an active order.
     */
    public Optional<Barista> findBusyBarista() {
        return baristaRepository.findAll().stream()
                .filter(barista -> barista.getStatus() == BaristaStatus.BUSY
                        && barista.getCurrentOrderId() != null)
                .findFirst();
    }

    /**
     * Complete the current order of any busy barista.
     */
    public Optional<Order> completeAnyBusyOrder() {
        Optional<Barista> busy = findBusyBarista();
        if (busy.isEmpty()) {
            return Optional.empty();
        }

        return completeCurrentOrder(busy.get().getId());
    }

    /**
     * Mark a barista's current order as COMPLETED.
     * ─────────────────────────────────────────────
     * Steps:
     *   1. Find the barista by ID
     *   2. Find and complete the current order
     *   3. Update skip counters on remaining WAITING orders (fairness tracking)
     *   4. Reset barista → IDLE / available
     *   5. Auto-assign the next highest-priority order to this barista
     *
     * @param baristaId the barista completing their order
     * @return the completed order, or empty if barista not found / no current order
     */
    public Optional<Order> completeCurrentOrder(String baristaId) {
        if (baristaId == null || baristaId.isBlank()) {
            log.warn("Barista id is missing.");
            return Optional.empty();
        }
        // Step 1: Find barista
        Optional<Barista> optBarista = baristaRepository.findById(baristaId);
        if (optBarista.isEmpty()) {
            log.warn("Barista '{}' not found.", baristaId);
            return Optional.empty();
        }

        Barista barista = optBarista.get();

        // Guard: barista must have a current order
        if (barista.getCurrentOrderId() == null) {
            log.warn("Barista '{}' has no current order to complete.", barista.getName());
            return Optional.empty();
        }

        // Step 2: Complete the order
        String currentOrderId = barista.getCurrentOrderId();
        if (currentOrderId == null) {
            log.warn("Barista '{}' has no current order to complete.", barista.getName());
            return Optional.empty();
        }

        Optional<Order> optOrder = orderRepository.findById(currentOrderId);
        if (optOrder.isEmpty()) {
            log.error("Order '{}' referenced by barista '{}' not found in database.",
                    currentOrderId, barista.getName());
            return Optional.empty();
        }

        Order order = optOrder.get();
        order.setStatus(OrderStatus.COMPLETED);
        order.setCompletedAt(LocalDateTime.now());
        orderRepository.save(order);

        log.info("✓ COMPLETED: Order '{}' [{}] for '{}' by barista '{}'",
                order.getId(), order.getDrinkType(), order.getCustomerName(), barista.getName());

        // Resolve any lingering alerts for this order
        alertService.resolveAlertsForOrder(order.getId());

        // Step 3: Update skip counters for fairness
        // Any WAITING order that arrived BEFORE this completed order was "skipped"
        updateSkipCounters(order);

        // Step 4: Reset barista → IDLE
        barista.setStatus(BaristaStatus.IDLE);
        barista.setAvailable(true);
        barista.setCurrentOrderId(null);
        barista.setTotalOrdersCompleted(barista.getTotalOrdersCompleted() + 1);
        barista.setWorkloadCounter(barista.getWorkloadCounter() + 1);
        baristaRepository.save(barista);

        // Step 5: Auto-assign waiting orders to all available baristas
        schedulerService.assignAllAvailableBaristas();

        return Optional.of(order);
    }

    /**
     * Fairness: update skip counters.
     * ───────────────────────────────
     * When an order is completed, any WAITING order that arrived earlier
     * (lower arrivalSequence) has effectively been "skipped" one more time.
     *
     * This counter feeds into the PriorityScoringEngine's skip penalty boost:
     *   - 1–2 skips: tolerated (quick drinks legitimately jump ahead)
     *   - 3+ skips: +20 priority per extra skip → pushes the order up
     */
    private void updateSkipCounters(Order completedOrder) {
        List<Order> waitingOrders = orderRepository.findByStatusOrderByCreatedAtAsc(OrderStatus.WAITING);

        for (Order waiting : waitingOrders) {
            // If this waiting order arrived before the completed order, it was skipped
            if (waiting.getArrivalSequence() < completedOrder.getArrivalSequence()) {
                waiting.setTimesSkipped(waiting.getTimesSkipped() + 1);
                log.debug("Order '{}' for '{}' skip count → {}",
                        waiting.getId(), waiting.getCustomerName(), waiting.getTimesSkipped());
            }
        }

        if (!waitingOrders.isEmpty()) {
            orderRepository.saveAll(waitingOrders);
        }
    }
}
