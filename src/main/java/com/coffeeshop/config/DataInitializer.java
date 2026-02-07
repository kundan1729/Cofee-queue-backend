package com.coffeeshop.config;

import com.coffeeshop.enums.BaristaStatus;
import com.coffeeshop.model.Barista;
import com.coffeeshop.repository.BaristaRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Data Initializer
 * ================
 * Seeds the database with 3 baristas on application startup
 * if none exist yet. This ensures the coffee shop is always
 * staffed and ready to accept assignments.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class DataInitializer implements CommandLineRunner {

    private final BaristaRepository baristaRepository;

    @Override
    @SuppressWarnings("null")
    public void run(String... args) {
        if (baristaRepository.count() > 0) {
            List<Barista> existing = baristaRepository.findAll();
            for (Barista barista : existing) {
                barista.setStatus(BaristaStatus.IDLE);
                barista.setAvailable(true);
                barista.setCurrentOrderId(null);
            }
            baristaRepository.saveAll(existing);
            log.info("Baristas reset to IDLE/available (count={}).", existing.size());
            return;
        }

        List<Barista> baristas = List.of(
                Barista.builder()
                        .id("barista-1")
                        .name("Alex")
                        .status(BaristaStatus.IDLE)
                        .available(true)
                        .build(),
                Barista.builder()
                        .id("barista-2")
                        .name("Jordan")
                        .status(BaristaStatus.IDLE)
                        .available(true)
                        .build(),
                Barista.builder()
                        .id("barista-3")
                        .name("Sam")
                        .status(BaristaStatus.IDLE)
                        .available(true)
                        .build()
        );

        baristaRepository.saveAll(baristas);
        log.info("Initialized 3 baristas: Alex, Jordan, Sam.");
    }
}
