package com.wattwise.ai.data;

import com.wattwise.ai.data.model.Appliance;

import java.util.List;

/**
 * SOFTWARE-BASED ELECTRICAL RISK CHECK (estimate only!)
 *
 * The user creates circuits (name, voltage, breaker rating) and assigns
 * appliances to them. We then compute the total current drawn by the
 * assigned appliances and compare it with the breaker rating.
 *
 * HONESTY RULES (on purpose):
 *  - This is a software estimate from the numbers the user entered.
 *  - It does NOT detect real faults, damaged wiring or fire risk.
 *  - When a circuit looks overloaded we recommend a professional
 *    inspection - we never claim to diagnose anything.
 */
public class CircuitCalculator {

    /**
     * Total power of the appliances assigned to one circuit (watts).
     * Label-based appliances (fridges, freezers) are converted to an
     * average wattage: kWh/day x 1000 / 24.
     */
    public static double totalWatts(List<Appliance> appliances) {
        double total = 0.0;
        for (Appliance a : appliances) {
            if (EnergyCalculator.useLabelMode(a)) {
                total += a.getLabelKwhPerDay() * 1000.0 / 24.0;
            } else {
                total += a.getPowerWatts();
            }
        }
        return total;
    }

    /** Current in amps: I = P / V (never divide by zero). */
    public static double currentAmps(double totalWatts, double voltage) {
        if (voltage <= 0.0) {
            return 0.0;
        }
        return totalWatts / voltage;
    }

    /** TRUE when the estimated current exceeds the breaker rating. */
    public static boolean isOverloaded(double currentAmps, double breakerRatingA) {
        return breakerRatingA > 0.0 && currentAmps > breakerRatingA;
    }

    /** How full the breaker is, in percent (0-100+). */
    public static int usagePercent(double currentAmps, double breakerRatingA) {
        if (breakerRatingA <= 0.0) {
            return 0;
        }
        return (int) Math.round(currentAmps / breakerRatingA * 100.0);
    }
}
