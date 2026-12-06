package com.wattwise.ai.data;

import java.util.List;
import java.util.Locale;

/**
 * ELECTRICITY BILL ANALYSIS  (AI feature #5)
 *
 * Compares a bill entered by the user (or read from a photo with OCR)
 * with the estimate computed from the appliances in the database.
 *
 * HONESTY RULES
 *  - The "estimated" value always comes from the user's own data.
 *  - The "billed" value always comes from the user's bill.
 *  - We never claim the bill is wrong: differences are explained
 *    (other rooms, other people, price changes) and we suggest
 *    verifying the tariff - never that anything is broken.
 */
public class BillAnalyzer {

    /** Result of one analysis: a short text for the screen. */
    public static class Analysis {
        public final String summary;
        public final double billedKwh;
        public final double estimatedKwh;
        public final double differenceKwh;

        public Analysis(String summary, double billedKwh, double estimatedKwh, double differenceKwh) {
            this.summary = summary;
            this.billedKwh = billedKwh;
            this.estimatedKwh = estimatedKwh;
            this.differenceKwh = differenceKwh;
        }
    }

    /**
     * @param billedKwh   consumption shown on the bill (kWh)
     * @param appliances  appliances stored in the database
     * @param tariff      current STEG tariff configuration
     */
    public static Analysis analyze(double billedKwh, List<com.wattwise.ai.data.model.Appliance> appliances, TariffConfig tariff) {
        double estimatedKwh = EnergyCalculator.homeMonthlyKwh(appliances);
        double difference = billedKwh - estimatedKwh;
        double billFromEstimate = BillCalculator.estimateBillTnd(estimatedKwh, tariff);
        double billFromBilled = BillCalculator.estimateBillTnd(billedKwh, tariff);

        StringBuilder sb = new StringBuilder();
        sb.append(String.format(Locale.US, "Billed: %s kWh   |   Estimated from your appliances: %s kWh\n",
            EnergyCalculator.formatKwh(billedKwh), EnergyCalculator.formatKwh(estimatedKwh)));

        if (Math.abs(difference) < 0.5) {
            sb.append("Your bill matches the estimate very closely - nice work.\n");
        } else if (difference > 0) {
            sb.append(String.format(Locale.US,
                "The bill is %s kWh HIGHER than your estimate.\n",
                EnergyCalculator.formatKwh(difference)));
            sb.append("Possible reasons: other rooms or appliances not entered yet, higher use than usual,\n");
            sb.append("or the tariff rates need updating. Nothing here means a fault - just check your data.\n");
        } else {
            sb.append(String.format(Locale.US,
                "The bill is %s kWh LOWER than your estimate.\n",
                EnergyCalculator.formatKwh(-difference)));
            sb.append("Possible reasons: appliances entered with higher power or hours than reality,\n");
            sb.append("or you were away part of the month. Adjust the hours in My Home to refine the estimate.\n");
        }

        if (tariff.isConfigured()) {
            sb.append(String.format(Locale.US,
                "\nEstimated bill for your data: %s TND   |   Estimated bill for the billed kWh: %s TND",
                BillCalculator.formatTnd(billFromEstimate), BillCalculator.formatTnd(billFromBilled)));
        } else {
            sb.append("\nSTEG tariff not configured - enter verified rates to compare money amounts.");
        }

        return new Analysis(sb.toString(), billedKwh, estimatedKwh, difference);
    }
}
