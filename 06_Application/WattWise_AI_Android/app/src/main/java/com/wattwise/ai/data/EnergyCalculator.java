package com.wattwise.ai.data;

import com.wattwise.ai.data.model.Appliance;
import java.util.Locale;

/**
 * All energy calculations of the app live here, in one small, easy-to-read file.
 * Everything is a "pure" function (no Android APIs), so we can unit-test it.
 *
 * Main formula (constant-power appliance):
 *
 *     Monthly kWh = Power (W) x Hours per day x Days per month / 1000
 *
 * Label-based formula (appliances that cycle, e.g. refrigerators):
 *
 *     Monthly kWh = Label kWh per day x Days per month
 */
public class EnergyCalculator {

    public static final double DEFAULT_DAYS_PER_MONTH = 30.0;

    /** Monthly consumption of ONE appliance, in kWh. */
    public static double monthlyKwh(Appliance appliance) {
        if (useLabelMode(appliance)) {
            return appliance.getLabelKwhPerDay() * appliance.getDaysPerMonth();
        }
        return appliance.getPowerWatts() * appliance.getHoursPerDay() * appliance.getDaysPerMonth() / 1000.0;
    }

    /** Monthly consumption of a whole room, in kWh. */
    public static double roomMonthlyKwh(java.util.List<Appliance> appliances) {
        double total = 0.0;
        for (Appliance a : appliances) {
            total += monthlyKwh(a);
        }
        return total;
    }

    /** Monthly consumption of the whole home, in kWh. */
    public static double homeMonthlyKwh(java.util.List<Appliance> appliances) {
        return roomMonthlyKwh(appliances);
    }

    /** TRUE when the appliance uses label consumption (and the value is usable). */
    public static boolean useLabelMode(Appliance appliance) {
        return appliance.isUseLabelConsumption() && appliance.getLabelKwhPerDay() > 0.0;
    }

    /** kWh rounded to 1 decimal, always with Western digits (e.g. "123.4"). */
    public static String formatKwh(double value) {
        return String.format(Locale.US, "%.1f", value);
    }

    /** Milli-kWh (0.001 kWh) rounding helper used to avoid 0.0000001 display noise. */
    public static double roundTo1Decimal(double value) {
        return Math.round(value * 10.0) / 10.0;
    }
}
