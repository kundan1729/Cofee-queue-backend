package com.coffeeshop.service;

import com.coffeeshop.dto.SimulationBaristaStats;
import com.coffeeshop.dto.SimulationFrequencyRow;
import com.coffeeshop.dto.SimulationOrderRow;
import com.coffeeshop.dto.SimulationRequest;
import com.coffeeshop.dto.SimulationResponse;
import com.coffeeshop.dto.SimulationSlotStats;
import com.coffeeshop.dto.SimulationSummary;
import com.coffeeshop.engine.PriorityScoringEngine;
import com.coffeeshop.enums.CustomerType;
import com.coffeeshop.enums.DrinkType;
import com.coffeeshop.enums.LoyaltyType;
import com.coffeeshop.model.Order;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;

@Service
@RequiredArgsConstructor
public class SimulationService {

    private static final int BARISTA_COUNT = 3;
    private static final int SLOT_MINUTES = 30;
    private static final int TEST_2_WINDOW_MINUTES = 180;
    private static final double ARRIVAL_LAMBDA_PER_MINUTE = 1.4;
    private static final double NEW_CUSTOMER_RATE = 0.7;
    private static final double GOLD_CUSTOMER_RATE = 0.1;
    private static final int FAIRNESS_TOLERANCE = 2;
    private static final double MAX_WAIT_MINUTES = 10.0;

    // Base frequencies from requirements (must not exceed these)
    private static final Map<DrinkType, Double> BASE_FREQUENCIES = new LinkedHashMap<>();
    static {
        BASE_FREQUENCIES.put(DrinkType.COLD_BREW, 25.0);
        BASE_FREQUENCIES.put(DrinkType.ESPRESSO, 20.0);
        BASE_FREQUENCIES.put(DrinkType.AMERICANO, 15.0);
        BASE_FREQUENCIES.put(DrinkType.CAPPUCCINO, 20.0);
        BASE_FREQUENCIES.put(DrinkType.LATTE, 12.0);
        BASE_FREQUENCIES.put(DrinkType.MOCHA, 8.0);
    }

    private final PriorityScoringEngine scoringEngine;

    public SimulationResponse runSimulation(SimulationRequest request) {
        SimulationTestCase resolved = SimulationTestCase.from(request.getTestCase());
        LocalDateTime baseTime = LocalDateTime.of(2024, 1, 1, 7, 0);

        // Build frequency map with optional custom tiers
        Map<DrinkType, Double> frequencies = buildFrequencyMap(request);

        List<SimOrder> orders = generateOrders(resolved, baseTime, frequencies);
        SimulationResult result = simulateQueue(orders, baseTime);

        // Build frequency analytics (include both completed + abandoned)
        List<SimOrder> allOrders = new ArrayList<>(result.completedOrders);
        allOrders.addAll(result.abandonedOrdersList);
        List<SimulationFrequencyRow> frequencyAnalytics = buildFrequencyAnalytics(allOrders, frequencies);

        SimulationSummary summary = SimulationSummary.builder()
                .totalOrders(result.totalOrders)
                .abandonedOrders(result.abandonedOrders)
                .avgWaitMinutes(round(result.avgWaitMinutes))
                .maxWaitMinutes(round(result.maxWaitMinutes))
                .timeoutRatePercent(round(result.timeoutRatePercent))
                .fairnessViolations(result.fairnessViolations)
                .complaints(result.complaints)
                .utilizationPercent(round(result.utilizationPercent))
                .build();

        SimulationBaristaStats baristas = SimulationBaristaStats.builder()
                .b1AvgWaitMinutes(round(result.baristaAvgWait[0]))
                .b2AvgWaitMinutes(round(result.baristaAvgWait[1]))
                .b3AvgWaitMinutes(round(result.baristaAvgWait[2]))
                .build();

        List<SimulationSlotStats> slots = buildSlotStats(result, resolved);
        List<SimulationOrderRow> orderRows = buildOrderRows(result.completedOrders);
        // Add abandoned orders to the list
        for (SimOrder abandoned : result.abandonedOrdersList) {
            orderRows.add(SimulationOrderRow.builder()
                    .arrivalMinutes(round(abandoned.arrivalTimeMinutes))
                    .drinkType(abandoned.drinkType.name())
                    .customerType(abandoned.customerType.name())
                    .loyaltyType(abandoned.loyaltyType.name())
                    .waitMinutes(round(abandoned.waitMinutes))
                    .assignedBarista("")
                    .status("ABANDONED")
                    .build());
        }

        return SimulationResponse.builder()
                .summary(summary)
                .baristas(baristas)
                .slots(slots)
                .orders(orderRows)
                .frequencyAnalytics(frequencyAnalytics)
                .build();
    }

    private Map<DrinkType, Double> buildFrequencyMap(SimulationRequest request) {
        return new LinkedHashMap<>(BASE_FREQUENCIES);
    }

    private List<SimOrder> generateOrders(SimulationTestCase testCase, LocalDateTime baseTime,
                                           Map<DrinkType, Double> frequencies) {
        Random rng = new Random();
        List<SimOrder> orders = new ArrayList<>();

        // Build cumulative distribution from frequency map
        List<DrinkType> drinkTypes = new ArrayList<>(frequencies.keySet());
        double[] cumulative = buildCumulativeDistribution(frequencies, drinkTypes);

        double time = 0.0;
        int targetCount = testCase == SimulationTestCase.TEST_1 ? 200 : Integer.MAX_VALUE;
        double timeLimit = testCase == SimulationTestCase.TEST_2 ? TEST_2_WINDOW_MINUTES : Double.MAX_VALUE;

        while (orders.size() < targetCount && time <= timeLimit) {
            time += sampleExponential(rng, ARRIVAL_LAMBDA_PER_MINUTE);
            if (time > timeLimit) {
                break;
            }

            DrinkType drinkType = sampleDrinkFromDistribution(rng, drinkTypes, cumulative);
            CustomerType customerType = rng.nextDouble() < NEW_CUSTOMER_RATE
                    ? CustomerType.NEW
                    : CustomerType.REGULAR;
            LoyaltyType loyaltyType = rng.nextDouble() < GOLD_CUSTOMER_RATE
                    ? LoyaltyType.GOLD
                    : LoyaltyType.NONE;

            SimOrder order = new SimOrder();
            order.arrivalTimeMinutes = time;
            order.drinkType = drinkType;
            order.customerType = customerType;
            order.loyaltyType = loyaltyType;
            order.arrivalSequence = orders.size() + 1;
            order.createdAt = baseTime.plusSeconds((long) (time * 60));
            order.prepMinutes = drinkType.getPrepTimeMinutes();
            order.estimatedPrepMinutes = order.prepMinutes;
            orders.add(order);
        }

        return orders;
    }

    private double[] buildCumulativeDistribution(Map<DrinkType, Double> frequencies, List<DrinkType> drinkTypes) {
        double total = frequencies.values().stream().mapToDouble(Double::doubleValue).sum();
        double[] cumulative = new double[drinkTypes.size()];
        double running = 0.0;
        for (int i = 0; i < drinkTypes.size(); i++) {
            running += frequencies.get(drinkTypes.get(i)) / total;
            cumulative[i] = running;
        }
        // Ensure last entry is 1.0
        if (cumulative.length > 0) {
            cumulative[cumulative.length - 1] = 1.0;
        }
        return cumulative;
    }

    private DrinkType sampleDrinkFromDistribution(Random rng, List<DrinkType> drinkTypes, double[] cumulative) {
        double pick = rng.nextDouble();
        for (int i = 0; i < cumulative.length; i++) {
            if (pick < cumulative[i]) {
                return drinkTypes.get(i);
            }
        }
        return drinkTypes.get(drinkTypes.size() - 1);
    }

    private List<SimulationFrequencyRow> buildFrequencyAnalytics(List<SimOrder> completedOrders,
                                                                   Map<DrinkType, Double> frequencies) {
        int total = completedOrders.size();

        // Count actual occurrences of each drink type
        Map<DrinkType, Integer> counts = new LinkedHashMap<>();
        for (DrinkType dt : frequencies.keySet()) {
            counts.put(dt, 0);
        }
        for (SimOrder order : completedOrders) {
            counts.merge(order.drinkType, 1, Integer::sum);
        }

        // Normalize expected percents to sum to 100
        double expectedTotal = frequencies.values().stream().mapToDouble(Double::doubleValue).sum();

        List<SimulationFrequencyRow> rows = new ArrayList<>();
        for (Map.Entry<DrinkType, Double> entry : frequencies.entrySet()) {
            DrinkType dt = entry.getKey();
            double expectedPct = (entry.getValue() / expectedTotal) * 100.0;
            int count = counts.getOrDefault(dt, 0);
            double actualPct = total == 0 ? 0.0 : (count * 100.0) / total;
            double deviation = actualPct - expectedPct;

            rows.add(SimulationFrequencyRow.builder()
                    .drinkType(dt.getDisplayName())
                    .prepMinutes(dt.getPrepTimeMinutes())
                    .expectedPercent(round(expectedPct))
                    .actualPercent(round(actualPct))
                    .count(count)
                    .deviationPercent(round(deviation))
                    .build());
        }

        return rows;
    }

    private SimulationResult simulateQueue(List<SimOrder> orders, LocalDateTime baseTime) {
        orders.sort(Comparator.comparingDouble(o -> o.arrivalTimeMinutes));

        double[] baristaAvailableAt = new double[BARISTA_COUNT];
        int[] baristaWorkload = new int[BARISTA_COUNT];
        List<SimOrder> waiting = new ArrayList<>();
        List<SimOrder> completed = new ArrayList<>();

        int index = 0;
        double currentTime = 0.0;

        List<SimOrder> abandoned = new ArrayList<>();

        while (index < orders.size() || !waiting.isEmpty() || hasBusyBarista(baristaAvailableAt, currentTime)) {
            double nextArrival = index < orders.size() ? orders.get(index).arrivalTimeMinutes : Double.MAX_VALUE;
            double nextFree = nextBaristaFree(baristaAvailableAt, currentTime);
            currentTime = Math.min(nextArrival, nextFree);

            while (index < orders.size() && orders.get(index).arrivalTimeMinutes <= currentTime) {
                waiting.add(orders.get(index));
                index += 1;
            }

            // Remove orders that have waited > 10 minutes (abandoned)
            final double checkTime = currentTime;
            waiting.removeIf(order -> {
                double waited = checkTime - order.arrivalTimeMinutes;
                if (waited > MAX_WAIT_MINUTES) {
                    order.waitMinutes = waited;
                    order.assignedBarista = -1;
                    abandoned.add(order);
                    return true;
                }
                return false;
            });

            boolean assigned = true;
            while (assigned) {
                int freeBarista = findFreeBarista(baristaAvailableAt, currentTime, baristaWorkload);
                if (freeBarista < 0 || waiting.isEmpty()) {
                    assigned = false;
                    continue;
                }

                SimOrder selected = selectOrder(waiting, baseTime, currentTime, baristaWorkload, freeBarista);
                assignOrder(selected, waiting, baristaAvailableAt, baristaWorkload, freeBarista, currentTime);
                completed.add(selected);
            }
        }

        return buildResults(completed, abandoned, baristaAvailableAt, baseTime);
    }

    private SimulationResult buildResults(List<SimOrder> completed, List<SimOrder> abandoned,
                                            double[] baristaAvailableAt, LocalDateTime baseTime) {
        SimulationResult result = new SimulationResult();
        result.totalOrders = completed.size() + abandoned.size();
        result.abandonedOrders = abandoned.size();

        double totalWait = 0.0;
        double maxWait = 0.0;
        int timeoutCount = 0;
        int complaints = 0;
        int fairnessViolations = 0;

        double[] baristaWaitTotals = new double[BARISTA_COUNT];
        int[] baristaCounts = new int[BARISTA_COUNT];

        for (SimOrder order : completed) {
            totalWait += order.waitMinutes;
            maxWait = Math.max(maxWait, order.waitMinutes);
            if (order.waitMinutes > MAX_WAIT_MINUTES) {
                timeoutCount += 1;
                complaints += 1;
            }
            if (order.timesSkipped > FAIRNESS_TOLERANCE) {
                fairnessViolations += 1;
            }
            if (order.assignedBarista >= 0) {
                baristaWaitTotals[order.assignedBarista] += order.waitMinutes;
                baristaCounts[order.assignedBarista] += 1;
            }
        }

        // All abandoned orders count as timeouts and complaints
        timeoutCount += abandoned.size();
        complaints += abandoned.size();
        for (SimOrder order : abandoned) {
            totalWait += order.waitMinutes;
            maxWait = Math.max(maxWait, order.waitMinutes);
        }

        int allOrders = completed.size() + abandoned.size();
        result.avgWaitMinutes = allOrders == 0 ? 0.0 : totalWait / allOrders;
        result.maxWaitMinutes = maxWait;
        result.timeoutRatePercent = allOrders == 0 ? 0.0 : (timeoutCount * 100.0) / allOrders;
        result.fairnessViolations = fairnessViolations;
        result.complaints = complaints;

        result.baristaAvgWait = new double[BARISTA_COUNT];
        for (int i = 0; i < BARISTA_COUNT; i += 1) {
            result.baristaAvgWait[i] = baristaCounts[i] == 0 ? 0.0 : baristaWaitTotals[i] / baristaCounts[i];
        }

        double totalBusy = 0.0;
        for (SimOrder order : completed) {
            totalBusy += order.prepMinutes;
        }
        double totalDuration = completed.isEmpty() ? 0.0 :
                completed.stream().mapToDouble(o -> o.endTimeMinutes).max().orElse(0.0);
        result.utilizationPercent = totalDuration == 0.0 ? 0.0 : (totalBusy / (totalDuration * BARISTA_COUNT)) * 100.0;
        result.completedOrders = completed;
        result.abandonedOrdersList = abandoned;
        result.totalDurationMinutes = totalDuration;
        return result;
    }

    private List<SimulationSlotStats> buildSlotStats(SimulationResult result, SimulationTestCase testCase) {
        int slots;
        if (testCase == SimulationTestCase.TEST_2) {
            slots = TEST_2_WINDOW_MINUTES / SLOT_MINUTES;
        } else {
            slots = Math.max(1, (int) Math.ceil(result.totalDurationMinutes / SLOT_MINUTES));
        }
        List<SimulationSlotStats> rows = new ArrayList<>();

        for (int i = 0; i < slots; i += 1) {
            double slotStart = i * SLOT_MINUTES;
            double slotEnd = slotStart + SLOT_MINUTES;

            List<SimOrder> inSlot = new ArrayList<>();
            List<SimOrder> completedInSlot = new ArrayList<>();
            double busyTime = 0.0;

            for (SimOrder order : result.completedOrders) {
                if (order.arrivalTimeMinutes >= slotStart && order.arrivalTimeMinutes < slotEnd) {
                    inSlot.add(order);
                }
                if (order.endTimeMinutes >= slotStart && order.endTimeMinutes < slotEnd) {
                    completedInSlot.add(order);
                }

                double overlapStart = Math.max(slotStart, order.startTimeMinutes);
                double overlapEnd = Math.min(slotEnd, order.endTimeMinutes);
                if (overlapEnd > overlapStart) {
                    busyTime += overlapEnd - overlapStart;
                }
            }

            double avgWait = averageWait(inSlot);
            double maxWait = maxWait(inSlot);
            double timeoutRate = timeoutRate(inSlot);
            int fairnessViolations = (int) inSlot.stream().filter(o -> o.timesSkipped > FAIRNESS_TOLERANCE).count();
                double utilization = (busyTime / (SLOT_MINUTES * BARISTA_COUNT)) * 100.0;

                rows.add(SimulationSlotStats.builder()
                    .timeSlot(formatSlotLabel(i))
                    .arrived(inSlot.size())
                    .completed(completedInSlot.size())
                    .avgWaitMinutes(round(avgWait))
                    .maxWaitMinutes(round(maxWait))
                    .timeoutRatePercent(round(timeoutRate))
                    .fairnessViolations(fairnessViolations)
                    .utilizationPercent(round(utilization))
                    .build());
        }

        return rows;
    }

    private List<SimulationOrderRow> buildOrderRows(List<SimOrder> completedOrders) {
        List<SimulationOrderRow> rows = new ArrayList<>();
        for (SimOrder order : completedOrders) {
            rows.add(SimulationOrderRow.builder()
                    .arrivalMinutes(round(order.arrivalTimeMinutes))
                    .drinkType(order.drinkType.name())
                    .customerType(order.customerType.name())
                    .loyaltyType(order.loyaltyType.name())
                    .waitMinutes(round(order.waitMinutes))
                    .assignedBarista(order.assignedBarista < 0 ? "" : "B" + (order.assignedBarista + 1))
                    .status("COMPLETED")
                    .build());
        }
        return rows;
    }

    private double averageWait(List<SimOrder> orders) {
        if (orders.isEmpty()) {
            return 0.0;
        }
        double total = 0.0;
        for (SimOrder order : orders) {
            total += order.waitMinutes;
        }
        return total / orders.size();
    }

    private double maxWait(List<SimOrder> orders) {
        double max = 0.0;
        for (SimOrder order : orders) {
            max = Math.max(max, order.waitMinutes);
        }
        return max;
    }

    private double timeoutRate(List<SimOrder> orders) {
        if (orders.isEmpty()) {
            return 0.0;
        }
        long count = orders.stream()
                .filter(order -> order.waitMinutes > MAX_WAIT_MINUTES)
                .count();
        return (count * 100.0) / orders.size();
    }

    private SimOrder selectOrder(List<SimOrder> waiting, LocalDateTime baseTime, double currentTime,
                                 int[] baristaWorkload, int baristaIndex) {
        SimOrder urgent = waiting.stream()
                .filter(order -> order.waitMinutes >= getThreshold(order))
                .min(Comparator.comparingDouble(o -> o.arrivalTimeMinutes))
                .orElse(null);
        if (urgent != null) {
            return urgent;
        }

        boolean overloaded = isOverloaded(baristaWorkload, baristaIndex);
        SimOrder best = null;
        int bestScore = Integer.MIN_VALUE;

        for (SimOrder order : waiting) {
            if (overloaded && order.estimatedPrepMinutes > 3) {
                continue;
            }
            Order scoringOrder = toOrder(order, baseTime);
            int score = scoringEngine.calculateScore(scoringOrder, baseTime.plusSeconds((long) (currentTime * 60)));
            if (score > bestScore) {
                bestScore = score;
                best = order;
            }
        }

        if (best != null) {
            return best;
        }

        return waiting.stream()
                .min(Comparator.comparingDouble(o -> o.arrivalTimeMinutes))
                .orElse(waiting.get(0));
    }

    private void assignOrder(SimOrder selected, List<SimOrder> waiting, double[] baristaAvailableAt,
                             int[] baristaWorkload, int baristaIndex, double currentTime) {
        for (SimOrder order : waiting) {
            if (order.arrivalSequence < selected.arrivalSequence) {
                order.timesSkipped += 1;
            }
        }

        selected.startTimeMinutes = Math.max(selected.arrivalTimeMinutes, currentTime);
        selected.waitMinutes = selected.startTimeMinutes - selected.arrivalTimeMinutes;
        selected.endTimeMinutes = selected.startTimeMinutes + selected.prepMinutes;
        selected.assignedBarista = baristaIndex;

        baristaAvailableAt[baristaIndex] = selected.endTimeMinutes;
        baristaWorkload[baristaIndex] += 1;
        waiting.remove(selected);
    }

    private boolean isOverloaded(int[] workloads, int baristaIndex) {
        int min = Integer.MAX_VALUE;
        for (int workload : workloads) {
            min = Math.min(min, workload);
        }
        return workloads[baristaIndex] - min >= 2;
    }

    private int findFreeBarista(double[] baristaAvailableAt, double currentTime, int[] workloads) {
        int index = -1;
        int minWorkload = Integer.MAX_VALUE;

        for (int i = 0; i < baristaAvailableAt.length; i += 1) {
            if (baristaAvailableAt[i] <= currentTime && workloads[i] <= minWorkload) {
                minWorkload = workloads[i];
                index = i;
            }
        }

        return index;
    }

    private double nextBaristaFree(double[] baristaAvailableAt, double currentTime) {
        double min = Double.MAX_VALUE;
        for (double time : baristaAvailableAt) {
            if (time > currentTime && time < min) {
                min = time;
            }
        }
        return min;
    }

    private boolean hasBusyBarista(double[] baristaAvailableAt, double currentTime) {
        for (double time : baristaAvailableAt) {
            if (time > currentTime) {
                return true;
            }
        }
        return false;
    }

    private double sampleExponential(Random rng, double lambdaPerMinute) {
        double u = Math.max(rng.nextDouble(), 1e-9);
        return -Math.log(u) / lambdaPerMinute;
    }

    private Order toOrder(SimOrder order, LocalDateTime baseTime) {
        return Order.builder()
                .createdAt(order.createdAt)
                .estimatedPrepTimeMinutes(order.estimatedPrepMinutes)
                .customerType(order.customerType)
                .loyaltyType(order.loyaltyType)
                .timesSkipped(order.timesSkipped)
                .build();
    }

    private double getThreshold(SimOrder order) {
        return MAX_WAIT_MINUTES;
    }

    private String formatSlotLabel(int index) {
        int startMinutes = 7 * 60 + index * SLOT_MINUTES;
        int endMinutes = startMinutes + SLOT_MINUTES;
        return formatTime(startMinutes) + "-" + formatTime(endMinutes) + " AM";
    }

    private String formatTime(int totalMinutes) {
        int hour = totalMinutes / 60;
        int minutes = totalMinutes % 60;
        return String.format(Locale.US, "%d:%02d", hour, minutes);
    }

    private double round(double value) {
        return Math.round(value * 10.0) / 10.0;
    }

    private enum SimulationTestCase {
        TEST_1,
        TEST_2;

        static SimulationTestCase from(String value) {
            if (value == null) {
                return TEST_1;
            }
            for (SimulationTestCase testCase : values()) {
                if (testCase.name().equalsIgnoreCase(value)) {
                    return testCase;
                }
            }
            return TEST_1;
        }
    }

    private static class SimOrder {
        double arrivalTimeMinutes;
        double startTimeMinutes;
        double endTimeMinutes;
        double waitMinutes;
        int prepMinutes;
        int timesSkipped;
        int assignedBarista = -1;
        long arrivalSequence;
        LocalDateTime createdAt;
        DrinkType drinkType;
        CustomerType customerType;
        LoyaltyType loyaltyType;
        int estimatedPrepMinutes;
    }

    private static class SimulationResult {
        int totalOrders;
        int abandonedOrders;
        double avgWaitMinutes;
        double maxWaitMinutes;
        double timeoutRatePercent;
        int fairnessViolations;
        int complaints;
        double utilizationPercent;
        double[] baristaAvgWait;
        List<SimOrder> completedOrders;
        List<SimOrder> abandonedOrdersList;
        double totalDurationMinutes;
    }
}
