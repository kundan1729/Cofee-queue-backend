package com.coffeeshop.controller;

import com.coffeeshop.dto.BaristaStatusResponse;
import com.coffeeshop.dto.CurrentOrderSummary;
import com.coffeeshop.enums.BaristaStatus;
import com.coffeeshop.model.Barista;
import com.coffeeshop.model.Order;
import com.coffeeshop.repository.OrderRepository;
import com.coffeeshop.service.BaristaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/barista")
@RequiredArgsConstructor
@Tag(name = "Barista Status", description = "API for current barista status and completion")
public class BaristaStatusController {

    private final BaristaService baristaService;
    private final OrderRepository orderRepository;

    @GetMapping("/status")
    @Operation(summary = "Get current barista status (single — legacy)")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Status retrieved successfully")
    })
    public ResponseEntity<BaristaStatusResponse> getStatus() {
        Optional<Barista> busyBarista = baristaService.findBusyBarista();
        if (busyBarista.isEmpty()) {
            return ResponseEntity.ok(BaristaStatusResponse.builder()
                    .status(BaristaStatus.IDLE.name())
                    .currentOrder(null)
                    .build());
        }

        Barista barista = busyBarista.get();
        String currentOrderId = barista.getCurrentOrderId();
        Order order = currentOrderId == null
            ? null
            : orderRepository.findById(currentOrderId).orElse(null);

        CurrentOrderSummary currentOrder = null;
        if (order != null) {
            currentOrder = CurrentOrderSummary.builder()
                    .id(order.getId())
                    .drinkType(order.getDrinkType())
                    .startTime(order.getStartedAt())
                    .build();
        }

        return ResponseEntity.ok(BaristaStatusResponse.builder()
                .status(BaristaStatus.BUSY.name())
                .currentOrder(currentOrder)
                .build());
    }

    @GetMapping("/all")
    @Operation(summary = "Get all 3 baristas with current order details")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "All baristas retrieved")
    })
    public ResponseEntity<List<BaristaStatusResponse>> getAllBaristasStatus() {
        List<Barista> baristas = baristaService.getAllBaristas();
        List<BaristaStatusResponse> responses = baristas.stream().map(barista -> {
            CurrentOrderSummary currentOrder = null;
            if (barista.getCurrentOrderId() != null) {
                Order order = orderRepository.findById(barista.getCurrentOrderId()).orElse(null);
                if (order != null) {
                    currentOrder = CurrentOrderSummary.builder()
                            .id(order.getId())
                            .drinkType(order.getDrinkType())
                            .startTime(order.getStartedAt())
                            .customerName(order.getCustomerName())
                            .build();
                }
            }
            return BaristaStatusResponse.builder()
                    .baristaId(barista.getId())
                    .baristaName(barista.getName())
                    .status(barista.getStatus().name())
                    .currentOrder(currentOrder)
                    .totalOrdersCompleted(barista.getTotalOrdersCompleted())
                    .workloadCounter(barista.getWorkloadCounter())
                    .build();
        }).collect(Collectors.toList());
        return ResponseEntity.ok(responses);
    }

    @PostMapping("/complete")
    @Operation(summary = "Complete current order")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Completion attempted")
    })
    public ResponseEntity<Map<String, Object>> completeCurrentOrder() {
        boolean success = baristaService.completeAnyBusyOrder().isPresent();
        return ResponseEntity.ok(Map.of("success", success));
    }
}
