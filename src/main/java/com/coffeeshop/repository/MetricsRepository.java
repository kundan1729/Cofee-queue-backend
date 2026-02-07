package com.coffeeshop.repository;

import com.coffeeshop.model.Metrics;
import org.springframework.stereotype.Repository;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Repository
public class MetricsRepository {

    private final Map<String, Metrics> store = new ConcurrentHashMap<>();

    public Metrics save(Metrics metrics) {
        if (metrics.getId() == null) {
            metrics.setId(UUID.randomUUID().toString());
        }
        store.put(metrics.getId(), metrics);
        return metrics;
    }

    public Optional<Metrics> findById(String id) {
        return Optional.ofNullable(store.get(id));
    }

    public List<Metrics> findAll() {
        return new ArrayList<>(store.values());
    }

    public long count() {
        return store.size();
    }

    public void deleteAll() {
        store.clear();
    }
}
