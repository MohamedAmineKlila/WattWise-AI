package com.wattwise.ai;

import com.wattwise.ai.data.BillCalculator;
import com.wattwise.ai.data.TariffConfig;
import com.wattwise.ai.data.TariffTranche;

import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class BillCalculatorTest {

    @Test
    public void unconfiguredTariffGivesZeroWeNeverInventPrices() {
        TariffConfig tariff = new TariffConfig(); // all rates = 0.0 (default)
        assertFalse(tariff.isConfigured());
        assertEquals(0.0, BillCalculator.estimateBillTnd(500.0, tariff), 0.0001);
    }

    @Test
    public void flatRateInTheLastTranchePricesEverything() {
        // Simple flat tariff: 0.200 TND/kWh, no fee.
        List<TariffTranche> tranches = new ArrayList<>();
        tranches.add(new TariffTranche(0.0, 0.0));
        tranches.add(new TariffTranche(0.0, 0.0));
        tranches.add(new TariffTranche(Double.POSITIVE_INFINITY, 0.200));
        TariffConfig tariff = new TariffConfig(0.0, tranches);
        assertTrue(tariff.isConfigured());
        assertEquals(20.0, BillCalculator.estimateBillTnd(100.0, tariff), 0.0001);
    }

    @Test
    public void progressiveTranchesPlusSubscriptionFee() {
        // fee 5 TND; first 100 kWh at 0.100; 100-300 kWh at 0.150; above at 0.200
        List<TariffTranche> tranches = new ArrayList<>();
        tranches.add(new TariffTranche(100.0, 0.100));
        tranches.add(new TariffTranche(300.0, 0.150));
        tranches.add(new TariffTranche(Double.POSITIVE_INFINITY, 0.200));
        TariffConfig tariff = new TariffConfig(5.0, tranches);

        // 100 kWh: 5 + 100 x 0.100 = 15 TND
        assertEquals(15.0, BillCalculator.estimateBillTnd(100.0, tariff), 0.0001);

        // 400 kWh: 5 + (100 x 0.100) + (200 x 0.150) + (100 x 0.200) = 5+10+30+20 = 65 TND
        assertEquals(65.0, BillCalculator.estimateBillTnd(400.0, tariff), 0.0001);
    }

    @Test
    public void zeroConsumptionCostsNothingButKeepsTheFee() {
        TariffConfig tariff = new TariffConfig(7.5, new ArrayList<>(java.util.Arrays.asList(
            new TariffTranche(Double.POSITIVE_INFINITY, 0.200)
        )));
        assertEquals(7.5, BillCalculator.estimateBillTnd(0.0, tariff), 0.0001);
        assertEquals(7.5, BillCalculator.estimateBillTnd(-10.0, tariff), 0.0001);
    }

    @Test
    public void formatTndShowsThreeDecimals() {
        assertEquals("12.345", BillCalculator.formatTnd(12.345));
        assertEquals("0.000", BillCalculator.formatTnd(0.0));
    }

    @Test
    public void breakdownProducesOneLinePerUsedTranche() {
        List<TariffTranche> tranches = new ArrayList<>();
        tranches.add(new TariffTranche(100.0, 0.100));
        tranches.add(new TariffTranche(Double.POSITIVE_INFINITY, 0.200));
        TariffConfig tariff = new TariffConfig(0.0, tranches);
        List<String> lines = BillCalculator.breakdown(150.0, tariff);
        assertEquals(2, lines.size());
        assertTrue(lines.get(0).contains("0.100"));
        assertTrue(lines.get(1).contains("0.200"));
    }
}
