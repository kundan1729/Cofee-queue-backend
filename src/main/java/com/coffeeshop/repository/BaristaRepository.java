package com.coffeeshop.repository;

import com.coffeeshop.model.Barista;
import org.springframework.stereotype.Repository;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

@Repository
public class BaristaRepository {

    private final Map<String, Barista> store = new ConcurrentHashMap<>();

    public Barista save(Barista barista) {
        if (barista.getId() == null) {
            barista.setId(UUID.randomUUID().toString());
        }
        store.put(barista.getId(), barista);
        return barista;
    }

    public Optional<Barista> findById(String id) {
        return Optional.ofNullable(store.get(id));
    }

    public List<Barista> findAll() {
        return new ArrayList<>(store.values());
    }

    public long count() {
        return store.size();
    }

    public List<Barista> saveAll(Iterable<Barista> baristas) {
        List<Barista> result = new ArrayList<>();
        for (Barista b : baristas) {
            result.add(save(b));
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

    public List<Barista> findByAvailableTrue() {
        return store.values().stream()
                .filter(Barista::isAvailable)
                .collect(Collectors.toList());
    }

    public long countByAvailableTrue() {
        return store.values().stream()
                .filter(Barista::isAvailable)
                .count();
    }
}
