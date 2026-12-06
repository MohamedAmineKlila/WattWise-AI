package com.wattwise.ai;

import com.wattwise.ai.data.CircuitCalculator;
import com.wattwise.ai.data.model.Appliance;

import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class CircuitCalculatorTest {

    private Appliance app(double watts) {
        Appliance a = new Appliance();
        a.setPowerWatts(watts);
        a.setHoursPerDay(1);
        a.setDaysPerMonth(30);
        return a;
    }

    @Test
    public void totalWatts_sumsPower() {
        List<Appliance> list = new ArrayList<>();
        list.add(app(2000));
        list.add(app(1200));
        list.add(app(1000));
        assertEquals(4200.0, CircuitCalculator.totalWatts(list), 0.001);
    }

    @Test
    public void currentAmps_dividesByVoltage() {
        assertEquals(18.26, CircuitCalculator.currentAmps(4200, 230), 0.01);
    }

    @Test
    public void isOverloaded_trueWhenAboveBreaker() {
        assertTrue(CircuitCalculator.isOverloaded(18.26, 16));
    }

    @Test
    public void isOverloaded_falseWhenBelow() {
        assertFalse(CircuitCalculator.isOverloaded(10.0, 16));
    }

    @Test
    public void currentAmps_zeroVoltage() {
        assertEquals(0.0, CircuitCalculator.currentAmps(1000, 0), 0.001);
    }
}