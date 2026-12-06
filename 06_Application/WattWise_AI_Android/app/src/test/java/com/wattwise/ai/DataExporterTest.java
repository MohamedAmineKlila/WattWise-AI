package com.wattwise.ai;

import com.wattwise.ai.data.DataExporter;
import com.wattwise.ai.data.TariffConfig;
import com.wattwise.ai.data.TariffTranche;
import com.wattwise.ai.data.model.Appliance;
import com.wattwise.ai.data.model.HomeRoom;

import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertTrue;

/**
 * Tests for the TXT export (the file built by DataExporter).
 * The exporter is pure Java, so it can be tested like the calculators.
 */
public class DataExporterTest {

    private final HomeRoom kitchen = new HomeRoom(1, "Kitchen");

    private Appliance kettle() {
        Appliance kettle = new Appliance(1, "Kettle", 100.0, 2.0);
        kettle.setDaysPerMonth(30.0);
        return kettle;
    }

    private Appliance fridge() {
        Appliance fridge = new Appliance(1, "Fridge", 0.0, 0.0);
        fridge.setDaysPerMonth(30.0);
        fridge.setUseLabelConsumption(true);
        fridge.setLabelKwhPerDay(0.95);
        return fridge;
    }

    @Test
    public void exportContainsEveryRoomAndAppliance() {
        List<HomeRoom> rooms = new ArrayList<>();
        rooms.add(kitchen);
        List<Appliance> appliances = new ArrayList<>();
        appliances.add(kettle());
        appliances.add(fridge());
        String text = DataExporter.buildText(rooms, appliances, new TariffConfig(), 0L);
        assertTrue(text.contains("ROOMS AND APPLIANCES"));
        assertTrue(text.contains("Kitchen (2 appliance(s))"));
        assertTrue(text.contains("Kettle"));
        assertTrue(text.contains("Fridge"));
        assertTrue(text.contains("Appliances: 2"));
        assertTrue(text.contains("Rooms: 1"));
    }

    @Test
    public void totalsMatchTheEnergyCalculator() {
        // Kettle: 100 W x 2 h/day x 30 days / 1000 = 6.0 kWh/month
        // Fridge: 0.95 kWh/day x 30 days            = 28.5 kWh/month
        List<HomeRoom> rooms = new ArrayList<>();
        rooms.add(kitchen);
        List<Appliance> appliances = new ArrayList<>();
        appliances.add(kettle());
        appliances.add(fridge());
        String text = DataExporter.buildText(rooms, appliances, new TariffConfig(), 0L);
        assertTrue(text.contains("Monthly consumption: 34.5 kWh"));
        assertTrue(text.contains("6.0 kWh/month"));
        assertTrue(text.contains("label: 0.95 kWh/day x 30 days/month"));
    }

    @Test
    public void unconfiguredTariffIsHonestlyReported() {
        String text = DataExporter.buildText(new ArrayList<>(), new ArrayList<>(), new TariffConfig(), 0L);
        assertTrue(text.contains("Status: NOT configured"));
        assertTrue(text.contains("no official STEG prices"));
        assertTrue(text.contains("Estimated bill for 0.0 kWh: 0.000 TND"));
        assertTrue(text.contains("No rooms yet."));
    }

    @Test
    public void configuredTariffShowsFeeAndTranches() {
        List<TariffTranche> tranches = new ArrayList<>();
        tranches.add(new TariffTranche(100.0, 0.100));
        tranches.add(new TariffTranche(Double.POSITIVE_INFINITY, 0.200));
        TariffConfig tariff = new TariffConfig(1.5, tranches);
        String text = DataExporter.buildText(new ArrayList<>(), new ArrayList<>(), tariff, 0L);
        assertTrue(text.contains("Status: configured"));
        assertTrue(text.contains("Subscription fee: 1.500 TND"));
        assertTrue(text.contains("up to 100 kWh @ 0.100 TND/kWh"));
        assertTrue(text.contains("up to no limit kWh @ 0.200 TND/kWh"));
    }

    @Test
    public void suggestedFileNameIsATxtStartingWithWattwiseExport() {
        String name = DataExporter.suggestedFileName(0L);
        assertTrue(name.startsWith("wattwise_export_"));
        assertTrue(name.endsWith(".txt"));
    }
}
