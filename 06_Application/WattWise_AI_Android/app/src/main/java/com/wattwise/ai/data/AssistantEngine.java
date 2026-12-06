package com.wattwise.ai.data;

import com.wattwise.ai.data.model.Appliance;

import java.util.List;
import java.util.Locale;

/**
 * AI ENERGY ASSISTANT  (AI feature #1)
 *
 * Answers short questions about the user's own consumption
 * ("how much do I use?", "what is my biggest appliance?", "how to save?").
 *
 * HOW IT WORKS TODAY
 *  It is a small rule-based engine (keyword matching + the real numbers
 *  from the database). Everything it says is computed from the user's
 *  data - nothing is invented.
 *
 * HONESTY RULE
 *  When an AI language API is configured (see AiClient / AI_SETUP.md),
 *  the same question is sent to the model instead, and the answer is
 *  clearly labelled. Until then the assistant says it runs in local mode
 *  - we never pretend a cloud AI answered.
 */
public class AssistantEngine {

    /** Result of one question: the reply text + which engine produced it. */
    public static class Answer {
        public final String text;
        public final boolean fromCloudAi;

        public Answer(String text, boolean fromCloudAi) {
            this.text = text;
            this.fromCloudAi = fromCloudAi;
        }
    }

    /** Asks the assistant a question using the local rule-based engine. */
    public static Answer ask(String question, List<Appliance> appliances, TariffConfig tariff) {
        String q = question == null ? "" : question.toLowerCase(Locale.US);

        // --- Greetings ---
        if (q.trim().isEmpty() || q.contains("hello") || q.contains("hi ") || q.equals("hi")) {
            return new Answer("Hello! I am your WattWise energy assistant. " +
                "Ask me things like \"how much do I use?\" or \"what consumes the most?\"", false);
        }

        // --- Total consumption ---
        if (q.contains("how much") || q.contains("consumption") || q.contains("total") || q.contains("use?")) {
            double total = EnergyCalculator.homeMonthlyKwh(appliances);
            if (appliances.isEmpty()) {
                return new Answer("You have no appliances yet, so your monthly consumption is 0.0 kWh. " +
                    "Add appliances in My Home and I will calculate everything for you.", false);
            }
            return new Answer(String.format(Locale.US,
                "Your estimated monthly consumption is %s kWh (from %d appliance(s)). " +
                    "Note: this is an estimate from the power and hours you entered.",
                EnergyCalculator.formatKwh(total), appliances.size()), false);
        }

        // --- Biggest consumer ---
        if (q.contains("biggest") || q.contains("most") || q.contains("top ") || q.contains("waste")) {
            Appliance top = null;
            double topKwh = 0.0;
            for (Appliance a : appliances) {
                double kwh = EnergyCalculator.monthlyKwh(a);
                if (kwh > topKwh) {
                    topKwh = kwh;
                    top = a;
                }
            }
            if (top == null || topKwh <= 0.0) {
                return new Answer("I could not find a consumer yet - add your appliances first.", false);
            }
            return new Answer(String.format(Locale.US,
                "Your biggest consumer is \"%s\": %s kWh/month (%s W, %s h/day). " +
                    "Focus on that one first to save the most energy.",
                top.getName(), EnergyCalculator.formatKwh(topKwh),
                trim(top.getPowerWatts()), trim(top.getHoursPerDay())), false);
        }

        // --- Bill / tariff ---
        if (q.contains("bill") || q.contains("cost") || q.contains("price") || q.contains("money")) {
            double total = EnergyCalculator.homeMonthlyKwh(appliances);
            double bill = BillCalculator.estimateBillTnd(total, tariff);
            if (!tariff.isConfigured()) {
                return new Answer(String.format(Locale.US,
                    "Your consumption is %s kWh/month, but the STEG tariff is not configured, " +
                        "so the estimate is 0.000 TND. Enter the verified rates from your STEG bill " +
                        "in the estimator to see a real number.",
                    EnergyCalculator.formatKwh(total)), false);
            }
            return new Answer(String.format(Locale.US,
                "For %s kWh/month your estimated bill is %s TND (rates you entered, estimate only).",
                EnergyCalculator.formatKwh(total), BillCalculator.formatTnd(bill)), false);
        }

        // --- Saving advice ---
        if (q.contains("save") || q.contains("tip") || q.contains("advice") || q.contains("reduce")) {
            return new Answer("Here is what I can suggest from your data:\n" +
                "- Unplug standby devices (chargers, TV boxes).\n" +
                "- Run the washing machine and dishwasher with full loads only.\n" +
                "- Prefer A+++ appliances and set the fridge to 4-5 °C.\n" +
                "Open the Recommendations screen for tips calculated from YOUR appliances.", false);
        }

        // --- Circuit / risk question ---
        if (q.contains("circuit") || q.contains("overload") || q.contains("risk")) {
            return new Answer("The Circuits screen estimates the current of each circuit " +
                "(I = total watts / voltage) and compares it with the breaker rating. " +
                "This is only a software estimate - for real wiring problems, ask a " +
                "professional electrician.", false);
        }

        // --- Fallback ---
        return new Answer("I can help with your consumption, your biggest appliance, " +
            "your estimated bill, saving tips and circuit checks. " +
            "(Local assistant mode - no AI API is configured yet.)", false);
    }

    /** "1500.0" -> "1500", "5.50" -> "5.5" (keeps answers easy to read). */
    private static String trim(double value) {
        if (value == Math.floor(value)) {
            return String.valueOf((long) value);
        }
        return String.format(Locale.US, "%.2f", value).replaceAll("0+$", "").replaceAll("\\.$", "");
    }
}
