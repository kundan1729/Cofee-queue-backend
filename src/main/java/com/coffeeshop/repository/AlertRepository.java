package com.coffeeshop.repository;

import com.coffeeshop.enums.AlertSeverity;
import com.coffeeshop.enums.AlertType;
import com.coffeeshop.model.Alert;
import org.springframework.stereotype.Repository;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

@Repository
public class AlertRepository {

    private final Map<String, Alert> store = new ConcurrentHashMap<>();

    public Alert save(Alert alert) {
        if (alert.getId() == null) {
            alert.setId(UUID.randomUUID().toString());
        }
        store.put(alert.getId(), alert);
        return alert;
    }

    public Optional<Alert> findById(String id) {
        return Optional.ofNullable(store.get(id));
    }

    public List<Alert> findAll() {
        return new ArrayList<>(store.values());
    }

    public long count() {
        return store.size();
    }

    public List<Alert> saveAll(Iterable<Alert> alerts) {
        List<Alert> result = new ArrayList<>();
        for (Alert a : alerts) {
            result.add(save(a));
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

    public List<Alert> findByResolvedFalseOrderByCreatedAtDesc() {
        return store.values().stream()
                .filter(a -> !a.isResolved())
                .sorted(Comparator.comparing(Alert::getCreatedAt).reversed())
                .collect(Collectors.toList());
    }

    public List<Alert> findAllByOrderByCreatedAtDesc() {
        return store.values().stream()
                .sorted(Comparator.comparing(Alert::getCreatedAt).reversed())
                .collect(Collectors.toList());
    }

    public long countByResolvedFalse() {
        return store.values().stream()
                .filter(a -> !a.isResolved())
                .count();
    }

    public Optional<Alert> findByOrderIdAndTypeAndSeverityAndResolvedFalse(
            String orderId, AlertType type, AlertSeverity severity) {
        return store.values().stream()
                .filter(a -> !a.isResolved()
                        && Objects.equals(a.getOrderId(), orderId)
                        && a.getType() == type
                        && a.getSeverity() == severity)
                .findFirst();
    }
}
