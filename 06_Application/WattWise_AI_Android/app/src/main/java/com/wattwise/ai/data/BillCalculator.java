package com.wattwise.ai.data;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Estimates the monthly electricity bill from the monthly consumption.
 *
 * Progressive-tranche formula (easy to explain in the presentation):
 *
 *     bill (TND) = subscription fee
 *                + kWh in tranche 1 x rate 1
 *                + kWh in tranche 2 x rate 2
 *                + ...
 *
 * With default rates (all 0.0) the result is 0.0 and the app shows
 * "tariff not configured" - we never invent official STEG prices.
 */
public class BillCalculator {

    /**
     * Estimates the monthly bill (TND) using the progressive tranche tariff.
     */
    public static double estimateBillTnd(double monthlyKwh, TariffConfig tariff) {
        if (monthlyKwh <= 0.0) {
            return tariff.getSubscriptionFeeTnd();
        }
        double bill = tariff.getSubscriptionFeeTnd();
        double remaining = monthlyKwh;
        double previousLimit = 0.0;
        for (TariffTranche tranche : tariff.getTranches()) {
            if (remaining <= 0.0) {
                break;
            }
            double span = tranche.getLimitKwh() - previousLimit; // size of this tranche
            double used = Math.min(remaining, span); // kWh that fall in it
            bill += used * tranche.getRateTndPerKwh();
            remaining -= used;
            previousLimit = tranche.getLimitKwh();
        }
        return bill;
    }

    /** TND formatted with 3 decimals (Tunisian invoices use millimes = 1/1000 TND). */
    public static String formatTnd(double value) {
        return String.format(Locale.US, "%.3f", value);
    }

    /**
     * Per-tranche breakdown, for the "details" list on the estimator screen.
     * Each entry: "0 - 100 kWh x 0.150 = 15.000 TND".
     */
    public static List<String> breakdown(double monthlyKwh, TariffConfig tariff) {
        List<String> lines = new ArrayList<>();
        double remaining = monthlyKwh;
        double previousLimit = 0.0;
        for (TariffTranche tranche : tariff.getTranches()) {
            if (remaining <= 0.0) {
                break;
            }
            double span = tranche.getLimitKwh() - previousLimit;
            double used = Math.min(remaining, span);
            String limitLabel = tranche.getLimitKwh() == Double.POSITIVE_INFINITY
                ? "no limit"
                : trim(tranche.getLimitKwh());
            lines.add(String.format(
                Locale.US,
                "%s - %s kWh x %s = %s TND",
                trim(previousLimit),
                limitLabel,
                String.format(Locale.US, "%.3f", tranche.getRateTndPerKwh()),
                formatTnd(used * tranche.getRateTndPerKwh())
            ));
            remaining -= used;
            previousLimit = tranche.getLimitKwh();
        }
        return lines;
    }

    /** "150.0" -> "150", "5.50" -> "5.5" (keeps the breakdown easy to read). */
    private static String trim(double value) {
        if (value == Math.floor(value)) {
            return String.valueOf((long) value);
        }
        return String.format(Locale.US, "%.1f", value);
    }
}
