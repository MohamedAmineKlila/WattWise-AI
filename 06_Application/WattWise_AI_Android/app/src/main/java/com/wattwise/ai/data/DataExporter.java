package com.wattwise.ai.data;

import com.wattwise.ai.data.model.Appliance;
import com.wattwise.ai.data.model.HomeRoom;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * EXPORT TO TXT  (Dashboard -> "Export to TXT")
 *
 * Builds ONE readable text file out of the whole database: every room,
 * every appliance, the STEG tariff and the totals.
 *
 * WHY a TXT file?
 *  It is the simplest export format for a student project: readable
 *  everywhere (Notepad), easy to paste into a report, and it is ONLY an
 *  export - the data itself stays in the SQLite database (LAB5
 *  practice, unchanged).
 *
 * The section labels are intentionally fixed in English, so two exports
 * always have exactly the same structure (it is a data file, not UI).
 * The messages shown on screen around it ARE translated
 * (res/values/ + res/values-fr/).
 */
public class DataExporter {

    /** Suggested file name, e.g. "wattwise_export_2026-11-19_1042.txt". */
    public static String suggestedFileName(long nowMillis) {
        String stamp = new SimpleDateFormat("yyyy-MM-dd_HHmm", Locale.US).format(new Date(nowMillis));
        return "wattwise_export_" + stamp + ".txt";
    }

    /** Builds the complete content of the TXT file. */
    public static String buildText(
        List<HomeRoom> rooms,
        List<Appliance> appliances,
        TariffConfig tariff,
        long nowMillis
    ) {
        double totalKwh = EnergyCalculator.homeMonthlyKwh(appliances);
        double bill = BillCalculator.estimateBillTnd(totalKwh, tariff);
        String generated = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(new Date(nowMillis));

        StringBuilder sb = new StringBuilder();
        sb.append("=".repeat(64));
        sb.append("\n");
        sb.append(" WattWise - data export");
        sb.append("\n");
        sb.append(" Generated: ").append(generated);
        sb.append("\n");
        sb.append(" Source: WattWise database (SQLite)");
        sb.append("\n");
        sb.append("=".repeat(64));
        sb.append("\n");
        sb.append("\n");

        // ---- Rooms and appliances ----
        sb.append("ROOMS AND APPLIANCES");
        sb.append("\n");
        sb.append("-".repeat(64));
        sb.append("\n");
        if (rooms.isEmpty()) {
            sb.append("No rooms yet.");
        } else {
            for (HomeRoom room : rooms) {
                java.util.List<Appliance> roomAppliances = new java.util.ArrayList<>();
                for (Appliance a : appliances) {
                    if (a.getRoomId() == room.getId()) {
                        roomAppliances.add(a);
                    }
                }
                sb.append("\n");
                sb.append(room.getName() + " (" + roomAppliances.size() + " appliance(s))");
                sb.append("\n");
                if (roomAppliances.isEmpty()) {
                    sb.append("  (empty)");
                }
                for (Appliance appliance : roomAppliances) {
                    sb.append("\n");
                    sb.append("  - ").append(appliance.getName());
                    sb.append("\n");
                    sb.append("      ").append(describeUsage(appliance));
                    sb.append("\n");
                    sb.append("      consumption: " + EnergyCalculator.formatKwh(EnergyCalculator.monthlyKwh(appliance)) + " kWh/month");
                    sb.append("\n");
                }
            }
        }

        // ---- Totals ----
        sb.append("\n");
        sb.append("TOTAL");
        sb.append("\n");
        sb.append("-".repeat(64));
        sb.append("\n");
        sb.append("Rooms: " + rooms.size());
        sb.append("\n");
        sb.append("Appliances: " + appliances.size());
        sb.append("\n");
        sb.append("Monthly consumption: " + EnergyCalculator.formatKwh(totalKwh) + " kWh");

        // ---- STEG tariff (honesty rule: no invented prices) ----
        sb.append("\n");
        sb.append("STEG TARIFF");
        sb.append("\n");
        sb.append("-".repeat(64));
        sb.append("\n");
        if (tariff.isConfigured()) {
            sb.append("Status: configured (rates entered by the user)");
        } else {
            sb.append("Status: NOT configured (this project ships no official STEG prices)");
        }
        sb.append("\n");
        sb.append("Subscription fee: " + BillCalculator.formatTnd(tariff.getSubscriptionFeeTnd()) + " TND");
        sb.append("\n");
        sb.append("Tranches:");
        for (TariffTranche t : tariff.getTranches()) {
            String upTo = t.getLimitKwh() == Double.POSITIVE_INFINITY ? "no limit" : num(t.getLimitKwh());
            sb.append("\n");
            sb.append("  up to " + upTo + " kWh @ " + String.format(Locale.US, "%.3f", t.getRateTndPerKwh()) + " TND/kWh");
        }
        sb.append("\n");
        sb.append("Estimated bill for " + EnergyCalculator.formatKwh(totalKwh) + " kWh: " + BillCalculator.formatTnd(bill) + " TND");
        if (!tariff.isConfigured()) {
            sb.append("\n");
            sb.append("(0.000 because no official rates are configured)");
        }
        sb.append("\n");
        sb.append("End of export.");
        return sb.toString();
    }

    /** One line describing HOW an appliance consumes energy. */
    private static String describeUsage(Appliance appliance) {
        if (EnergyCalculator.useLabelMode(appliance)) {
            return "label: " + num(appliance.getLabelKwhPerDay()) + " kWh/day x " + num(appliance.getDaysPerMonth()) + " days/month";
        }
        return appliance.getPowerWatts() + " W x " + num(appliance.getHoursPerDay()) + " h/day x " + num(appliance.getDaysPerMonth()) + " days/month";
    }

    /** "150.0" -> "150", "5.50" -> "5.5" (keeps the file easy to read). */
    private static String num(double value) {
        if (value == Math.floor(value)) {
            return String.valueOf((long) value);
        }
        return String.format(Locale.US, "%.2f", value).replaceAll("0+$", "").replaceAll("\\.$", "");
    }
}
