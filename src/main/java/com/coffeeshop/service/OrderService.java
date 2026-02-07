package com.coffeeshop.service;

import com.coffeeshop.dto.CreateOrderResponse;
import com.coffeeshop.dto.OrderRequest;
import com.coffeeshop.dto.QueueOrderResponse;
import com.coffeeshop.enums.CustomerType;
import com.coffeeshop.enums.LoyaltyType;
import com.coffeeshop.enums.OrderStatus;
import com.coffeeshop.model.Order;
import com.coffeeshop.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

@Service
@RequiredArgsConstructor
public class OrderService {

    private static final int NUMBER_OF_BARISTAS = 3;
    private static final int EMERGENCY_THRESHOLD_NEW_MINUTES = 8;
    private static final int EMERGENCY_THRESHOLD_REGULAR_MINUTES = 10;

    private final OrderRepository orderRepository;
    private final SchedulerService schedulerService;

    /**
     * Create a new order and persist it with status WAITING.
     */
    public CreateOrderResponse createOrder(OrderRequest request) {
        // Assign a monotonically increasing arrival sequence for fairness tracking
        long nextSequence = orderRepository.count() + 1;

        String customerName = request.getCustomerName();
        if (customerName == null || customerName.isBlank()) {
            customerName = "Guest";
        }

        LoyaltyType loyaltyStatus = request.getLoyaltyStatus() != null
                ? request.getLoyaltyStatus()
                : LoyaltyType.NONE;

        Order order = Order.builder()
                .customerName(customerName)
                .drinkType(request.getDrinkType())
                .customerType(request.getCustomerType() != null ? request.getCustomerType() : CustomerType.NEW)
                .loyaltyType(loyaltyStatus)
                .status(OrderStatus.WAITING)
                .estimatedPrepTimeMinutes(request.getDrinkType().getPrepTimeMinutes())
                .createdAt(LocalDateTime.now())
                .arrivalSequence(nextSequence)
                .build();

        Order savedOrder = orderRepository.save(java.util.Objects.requireNonNull(order, "order"));

        // Recalculate priorities and assign to ALL available baristas
        schedulerService.recalculatePriorities();
        schedulerService.assignAllAvailableBaristas();

        long queueSize = orderRepository.countByStatus(OrderStatus.WAITING);
        int estimatedWait = calculateEstimatedWaitTime(queueSize);

        return toCreateResponse(savedOrder, estimatedWait);
    }

    /**
     * Retrieve all orders that are currently waiting, ordered by arrival time.
     */
    public List<QueueOrderResponse> getWaitingOrders() {
        List<Order> waitingOrders = orderRepository.findByStatusOrderByCreatedAtAsc(OrderStatus.WAITING);
        List<Order> inProgressOrders = orderRepository.findByStatusOrderByCreatedAtAsc(OrderStatus.IN_PROGRESS);
        LocalDateTime now = LocalDateTime.now();

        List<QueueOrderResponse> responses = new java.util.ArrayList<>();

        for (Order order : inProgressOrders) {
            boolean isEmergency = isEmergency(order, now);
            responses.add(toQueueResponse(order, 0, 0, isEmergency));
        }

        responses.addAll(IntStream.range(0, waitingOrders.size())
                .mapToObj(i -> {
                    Order order = waitingOrders.get(i);
                    int position = i + 1;
                    int estimatedWait = calculateEstimatedWaitForPosition(waitingOrders, i);
                    boolean isEmergency = isEmergency(order, now);
                    return toQueueResponse(order, position, estimatedWait, isEmergency);
                })
                .collect(Collectors.toList()));

        return responses;
    }

    /**
     * Mock wait-time estimation:
     * Assumes orders are distributed evenly across baristas.
     */
    private int calculateEstimatedWaitTime(long queueSize) {
        long ordersAhead = queueSize - 1; // exclude the just-placed order
        if (ordersAhead <= 0) return 0;

        // Average prep time ~4 min; orders split across baristas
        int avgPrepTime = 4;
        return (int) Math.ceil((double) (ordersAhead * avgPrepTime) / NUMBER_OF_BARISTAS);
    }

    /**
     * Estimate wait time for a specific position by summing prep times of preceding orders
     * and dividing across baristas.
     */
    private int calculateEstimatedWaitForPosition(List<Order> waitingOrders, int index) {
        if (index == 0) return 0;

        int totalPrepAhead = waitingOrders.subList(0, index).stream()
                .mapToInt(Order::getEstimatedPrepTimeMinutes)
                .sum();

        return (int) Math.ceil((double) totalPrepAhead / NUMBER_OF_BARISTAS);
    }

    private CreateOrderResponse toCreateResponse(Order order, int estimatedWaitMinutes) {
        return CreateOrderResponse.builder()
                .id(order.getId())
                .estimatedWaitTime(estimatedWaitMinutes)
                .priorityReason(determinePriorityReason(order))
                .build();
    }

    private QueueOrderResponse toQueueResponse(Order order, int queuePosition, int estimatedWaitMinutes,
                                               boolean isEmergency) {
        return QueueOrderResponse.builder()
                .id(order.getId())
                .drinkType(order.getDrinkType())
                .customerType(order.getCustomerType())
                .loyaltyStatus(order.getLoyaltyType())
                .isEmergency(isEmergency)
                .createdAt(order.getCreatedAt())
                .estimatedWaitTime(estimatedWaitMinutes)
                .status(order.getStatus())
                .build();
    }

    private boolean isEmergency(Order order, LocalDateTime now) {
        long waitMinutes = Duration.between(order.getCreatedAt(), now).toMinutes();
        int threshold = order.getCustomerType() == CustomerType.NEW
            ? EMERGENCY_THRESHOLD_NEW_MINUTES
            : EMERGENCY_THRESHOLD_REGULAR_MINUTES;
        return waitMinutes >= threshold;
    }

    private String determinePriorityReason(Order order) {
        if (order.getLoyaltyType() == LoyaltyType.GOLD) {
            return "GOLD_MEMBER";
        }
        return null;
    }
}
