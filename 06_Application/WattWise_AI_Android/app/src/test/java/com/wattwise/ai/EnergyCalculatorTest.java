package com.wattwise.ai;

import com.wattwise.ai.data.EnergyCalculator;
import com.wattwise.ai.data.model.Appliance;

import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class EnergyCalculatorTest {

    @Test
    public void constantPowerAppliance1500Wx2hx30daysEquals90kWh() {
        Appliance heater = new Appliance(1, "Heater", 1500.0, 2.0);
        heater.setDaysPerMonth(30.0);
        assertEquals(90.0, EnergyCalculator.monthlyKwh(heater), 0.0001);
    }

    @Test
    public void smallAppliance60Wx4hx30daysEquals7_2kWh() {
        Appliance tv = new Appliance(1, "TV", 60.0, 4.0);
        tv.setDaysPerMonth(30.0);
        assertEquals(7.2, EnergyCalculator.monthlyKwh(tv), 0.0001);
    }

    @Test
    public void labelModeFridge095kWhPerDayx30days() {
        Appliance fridge = new Appliance(1, "Fridge", 0.0, 0.0);
        fridge.setDaysPerMonth(30.0);
        fridge.setUseLabelConsumption(true);
        fridge.setLabelKwhPerDay(0.95);
        assertEquals(28.5, EnergyCalculator.monthlyKwh(fridge), 0.0001);
        assertTrue(EnergyCalculator.useLabelMode(fridge));
    }

    @Test
    public void labelModeIsIgnoredWhenLabelValueIsZero() {
        Appliance fridge = new Appliance(1, "Fridge", 100.0, 24.0);
        fridge.setDaysPerMonth(30.0);
        fridge.setUseLabelConsumption(true);
        fridge.setLabelKwhPerDay(0.0);
        assertFalse(EnergyCalculator.useLabelMode(fridge));
        // Falls back to power x hours: 100 x 24 x 30 / 1000 = 72 kWh
        assertEquals(72.0, EnergyCalculator.monthlyKwh(fridge), 0.0001);
    }

    @Test
    public void roomTotalIsTheSumOfItsAppliances() {
        Appliance a = new Appliance(1, "A", 1000.0, 1.0); // 30 kWh
        Appliance b = new Appliance(1, "B", 500.0, 2.0);  // 30 kWh
        Appliance c = new Appliance(1, "C", 0.0, 0.0);    // 30 kWh (label)
        c.setUseLabelConsumption(true);
        c.setLabelKwhPerDay(1.0);
        List<Appliance> appliances = new ArrayList<>();
        appliances.add(a);
        appliances.add(b);
        appliances.add(c);
        assertEquals(90.0, EnergyCalculator.roomMonthlyKwh(appliances), 0.0001);
    }

    @Test
    public void emptyListMeansZeroConsumptionNoCrash() {
        assertEquals(0.0, EnergyCalculator.homeMonthlyKwh(new ArrayList<>()), 0.0001);
    }

    @Test
    public void formatKwhRoundsToOneDecimal() {
        assertEquals("28.5", EnergyCalculator.formatKwh(28.456));
        assertEquals("0.0", EnergyCalculator.formatKwh(0.0));
    }
}
