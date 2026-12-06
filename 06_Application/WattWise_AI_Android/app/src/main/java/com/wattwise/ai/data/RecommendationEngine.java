package com.wattwise.ai.data;

import com.wattwise.ai.data.model.Appliance;

import java.util.ArrayList;
import java.util.List;

/**
 * PERSONALISED ENERGY RECOMMENDATIONS  (AI feature #2)
 *
 * Generates a short list of tips from the user's OWN data (rooms and
 * appliances stored in the SQLite database). This is a rule-based engine:
 * deterministic, testable, and 100% offline.
 *
 * HONESTY RULE: when an AI API is configured later, the same tips can be
 * rewritten by the model (see AiClient) - but the engine never invents
 * numbers: every figure comes from the database.
 */
public class RecommendationEngine {

    /** One recommendation: a title and a short explanation. */
    public static class Recommendation {
        public final String title;
        public final String detail;

        public Recommendation(String title, String detail) {
            this.title = title;
            this.detail = detail;
        }
    }

    /** Builds the personalised list for the current home. */
    public static List<Recommendation> generate(List<Appliance> appliances, TariffConfig tariff) {
        List<Recommendation> out = new ArrayList<>();

        if (appliances.isEmpty()) {
            out.add(new Recommendation(
                "Add your appliances first",
                "Open My Home, add a room, then add appliances (manually or by scanning a label). " +
                    "Recommendations will appear here once there is data."
            ));
            return out;
        }

        // 1) The biggest consumer - always the most useful tip.
        Appliance top = null;
        double topKwh = 0.0;
        for (Appliance a : appliances) {
            double kwh = EnergyCalculator.monthlyKwh(a);
            if (kwh > topKwh) {
                topKwh = kwh;
                top = a;
            }
        }
        if (top != null && topKwh > 0.0) {
            out.add(new Recommendation(
                "Start with \"" + top.getName() + "\"",
                "It is your biggest consumer with " + EnergyCalculator.formatKwh(topKwh) +
                    " kWh/month. Reducing its power or daily hours has the biggest effect."
            ));
        }

        // 2) Appliances running many hours per day.
        for (Appliance a : appliances) {
            if (!EnergyCalculator.useLabelMode(a) && a.getHoursPerDay() >= 12.0) {
                out.add(new Recommendation(
                    "Check the daily hours of \"" + a.getName() + "\"",
                    a.getPowerWatts() + " W running " + a.getHoursPerDay() +
                        " h/day is " + EnergyCalculator.formatKwh(EnergyCalculator.monthlyKwh(a)) +
                        " kWh/month. Could it switch off sooner?"
                ));
            }
        }

        // 3) Label-based appliances: confirm the value from the label.
        for (Appliance a : appliances) {
            if (EnergyCalculator.useLabelMode(a)) {
                out.add(new Recommendation(
                    "Verify the label of \"" + a.getName() + "\"",
                    "It uses label consumption (" + a.getLabelKwhPerDay() +
                        " kWh/day). Read the real kWh/24h value from the label to keep the estimate accurate."
                ));
            }
        }

        // 4) Tariff still not configured - honest reminder.
        if (!tariff.isConfigured()) {
            out.add(new Recommendation(
                "Configure your STEG tariff",
                "Without verified rates the bill stays at 0.000 TND. Enter the rates from your " +
                    "official STEG bill in the estimator to see a real estimate."
            ));
        }

        // 5) Generic standby tip (always true, no data needed).
        out.add(new Recommendation(
            "Cut the standby power",
            "Unplug chargers, TV boxes and consoles that stay on standby - they consume power 24/7."
        ));

        return out;
    }
}
