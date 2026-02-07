package com.coffeeshop.repository;

import com.coffeeshop.enums.OrderStatus;
import com.coffeeshop.model.Order;
import org.springframework.stereotype.Repository;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

@Repository
public class OrderRepository {

    private final Map<String, Order> store = new ConcurrentHashMap<>();

    public Order save(Order order) {
        if (order.getId() == null) {
            order.setId(UUID.randomUUID().toString());
        }
        store.put(order.getId(), order);
        return order;
    }

    public Optional<Order> findById(String id) {
        return Optional.ofNullable(store.get(id));
    }

    public List<Order> findAll() {
        return new ArrayList<>(store.values());
    }

    public long count() {
        return store.size();
    }

    public List<Order> saveAll(Iterable<Order> orders) {
        List<Order> result = new ArrayList<>();
        for (Order order : orders) {
            result.add(save(order));
        }
        return result;
    }

    public void deleteAll() {
        store.clear();
    }

    public void deleteById(String id) {
        store.remove(id);
    }

    // ── Custom query methods ──

    public List<Order> findByStatusOrderByCreatedAtAsc(OrderStatus status) {
        return store.values().stream()
                .filter(o -> o.getStatus() == status)
                .sorted(Comparator.comparing(Order::getCreatedAt))
                .collect(Collectors.toList());
    }

    public List<Order> findByStatusInOrderByCreatedAtAsc(List<OrderStatus> statuses) {
        return store.values().stream()
                .filter(o -> statuses.contains(o.getStatus()))
                .sorted(Comparator.comparing(Order::getCreatedAt))
                .collect(Collectors.toList());
    }

    public List<Order> findByStatus(OrderStatus status) {
        return store.values().stream()
                .filter(o -> o.getStatus() == status)
                .collect(Collectors.toList());
    }

    public long countByStatus(OrderStatus status) {
        return store.values().stream()
                .filter(o -> o.getStatus() == status)
                .count();
    }
}
