package com.coffeeshop.engine;

import com.coffeeshop.enums.CustomerType;
import com.coffeeshop.enums.LoyaltyType;
import com.coffeeshop.model.Order;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.LocalDateTime;

/**
 * Priority Scoring Engine
 * =======================
 * Calculates a dynamic priority score for each waiting order.
 *
 * Score breakdown (0–100 scale):
 *   - Wait time factor    : 40%  → longer wait = higher score
 *   - Complexity factor   : 25%  → simpler drinks score higher (clears queue faster)
 *   - Urgency factor      : 25%  → exponential boost as wait approaches 10 minutes
 *   - Loyalty bonus       : 10%  → GOLD members get full 10 points
 *
 * Fairness rules:
 *   - Orders skipped 1–2 times      → tolerated (quick drinks may jump ahead)
 *   - Orders skipped 3+ times       → +20 penalty boost per extra skip
 *   - Orders waiting > 8 minutes    → +50 emergency boost
 */
@Component
public class PriorityScoringEngine {

    // ── Weight constants ──
    private static final double WAIT_TIME_WEIGHT      = 0.40;
    private static final double COMPLEXITY_WEIGHT      = 0.25;
    private static final double URGENCY_WEIGHT         = 0.25;
    private static final double LOYALTY_WEIGHT         = 0.10;

    // ── Thresholds ──
    private static final int MAX_ACCEPTABLE_WAIT_REGULAR_MINUTES = 10;
    private static final int MAX_ACCEPTABLE_WAIT_NEW_MINUTES = 8;
    private static final int EMERGENCY_THRESHOLD_MINUTES = 8;
    private static final int EMERGENCY_BOOST             = 50;

    // ── Fairness constants ──
    private static final int SKIP_TOLERANCE          = 2;   // allow 1–2 skips for quick orders
    private static final int SKIP_PENALTY_PER_EXTRA  = 20;  // +20 pts for each skip beyond tolerance

    // ── Prep-time range for normalization (min/max across DrinkType) ──
    private static final int MIN_PREP_TIME = 1;   // Cold Brew
    private static final int MAX_PREP_TIME = 6;   // Mocha / Frappuccino

    /**
     * Calculate the overall priority score for an order.
     * Higher score = should be served sooner.
     *
     * @param order the waiting order
     * @param now   current timestamp (injected for testability)
     * @return integer priority score
     */
    public int calculateScore(Order order, LocalDateTime now) {
        int maxWaitMinutes = getMaxAcceptableWaitMinutes(order);
        double waitScore       = calculateWaitTimeScore(order, now, maxWaitMinutes);
        double complexityScore = calculateComplexityScore(order);
        double urgencyScore    = calculateUrgencyScore(order, now, maxWaitMinutes);
        double loyaltyScore    = calculateLoyaltyScore(order);

        // Weighted sum (each component is 0–100, weights sum to 1.0)
        double totalScore = (waitScore       * WAIT_TIME_WEIGHT)
                          + (complexityScore * COMPLEXITY_WEIGHT)
                          + (urgencyScore    * URGENCY_WEIGHT)
                          + (loyaltyScore    * LOYALTY_WEIGHT);

        // ── Emergency boost: order waiting > 8 minutes ──
        long waitMinutes = Duration.between(order.getCreatedAt(), now).toMinutes();
        if (waitMinutes >= EMERGENCY_THRESHOLD_MINUTES) {
            totalScore += EMERGENCY_BOOST;
        }

        // ── Fairness penalty boost: order skipped too many times ──
        totalScore += calculateSkipPenaltyBoost(order);

        return (int) Math.round(totalScore);
    }

    /**
     * WAIT TIME SCORE (40% weight)
     * ─────────────────────────────
     * Linear scale: 0 min wait → 0 pts, 10+ min wait → 100 pts.
     * Rewards orders that have been waiting the longest.
     */
    private double calculateWaitTimeScore(Order order, LocalDateTime now, int maxWaitMinutes) {
        long waitMinutes = Duration.between(order.getCreatedAt(), now).toMinutes();
        double normalized = Math.min((double) waitMinutes / maxWaitMinutes, 1.0);
        return normalized * 100;
    }

    /**
     * COMPLEXITY SCORE (25% weight)
     * ─────────────────────────────
     * Simpler (shorter prep) drinks score HIGHER because
     * serving them quickly reduces overall queue congestion.
     *
     * Formula: invert the prep-time range so 2 min → 100, 7 min → 0.
     */
    private double calculateComplexityScore(Order order) {
        int prepTime = order.getEstimatedPrepTimeMinutes();
        double normalized = 1.0 - ((double) (prepTime - MIN_PREP_TIME) / (MAX_PREP_TIME - MIN_PREP_TIME));
        return Math.max(0, Math.min(normalized * 100, 100));
    }

    /**
     * URGENCY SCORE (25% weight)
     * ──────────────────────────
     * Quadratic curve: stays low for short waits, rockets near 10 min.
     *   0 min →  0 pts
     *   5 min → 25 pts
     *   8 min → 64 pts
     *  10 min →100 pts
     */
    private double calculateUrgencyScore(Order order, LocalDateTime now, int maxWaitMinutes) {
        long waitMinutes = Duration.between(order.getCreatedAt(), now).toMinutes();
        double ratio = Math.min((double) waitMinutes / maxWaitMinutes, 1.0);
        return ratio * ratio * 100;
    }

    /**
     * LOYALTY SCORE (10% weight)
     * ──────────────────────────
     * GOLD → 100 pts (10 after weighting), NONE → 0.
     */
    private double calculateLoyaltyScore(Order order) {
        return order.getLoyaltyType() == LoyaltyType.GOLD ? 100.0 : 0.0;
    }

    private int getMaxAcceptableWaitMinutes(Order order) {
        return order.getCustomerType() == CustomerType.NEW
                ? MAX_ACCEPTABLE_WAIT_NEW_MINUTES
                : MAX_ACCEPTABLE_WAIT_REGULAR_MINUTES;
    }


    /**
     * SKIP PENALTY BOOST (fairness)
     * ─────────────────────────────
     * We allow 1–2 skips (tolerance) because quick drinks naturally
     * jump ahead via the complexity score — that's acceptable.
     *
     * But if an order has been skipped 3+ times, it means the system
     * is consistently serving later arrivals first. We add +20 priority
     * for each skip beyond the tolerance to push the order up.
     *
     * Example:
     *   timesSkipped = 0  → +0
     *   timesSkipped = 2  → +0  (within tolerance)
     *   timesSkipped = 3  → +20
     *   timesSkipped = 5  → +60
     */
    private double calculateSkipPenaltyBoost(Order order) {
        int skips = order.getTimesSkipped();
        if (skips <= SKIP_TOLERANCE) {
            return 0.0;
        }
        return (skips - SKIP_TOLERANCE) * SKIP_PENALTY_PER_EXTRA;
    }
}
