package com.wattwise.ai;

import com.wattwise.ai.data.OcrParser;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class OcrParserTest {

    @Test
    public void findsPowerInWatts() {
        assertEquals(1500.0, OcrParser.parsePower("BOSCH\n1500 W\n220-240V"), 0.0001);
        assertEquals(60.0, OcrParser.parsePower("Puissance nominale: 60W"), 0.0001);
    }

    @Test
    public void findsPowerInKilowattsAndConvertsToWatts() {
        assertEquals(750.0, OcrParser.parsePower("0.75 kW"), 0.0001);
    }

    @Test
    public void ignoresWattHours() {
        // "45 Wh" is a battery capacity, not a power value.
        assertNull(OcrParser.parsePower("45 Wh capacity"));
    }

    @Test
    public void findsKwhPer24HoursFridgeLabel() {
        OcrParser.ParseResult result = OcrParser.parse("BOSCH KGV39VLEA\n0.95 kWh/24h\nA+++");
        assertEquals(0.95, result.getKwhPerDay(), 0.0001);
    }

    @Test
    public void convertsYearlyConsumptionToPerDay() {
        OcrParser.ParseResult result = OcrParser.parse("Consommation: 120 kWh/an");
        assertEquals(120.0 / 365.0, result.getKwhPerDay(), 0.0001);
    }

    @Test
    public void suggestsTheFirstMeaningfulLineAsName() {
        OcrParser.ParseResult result = OcrParser.parse("SAMSUNG WW90T\n1400 W\nCE");
        assertEquals("SAMSUNG WW90T", result.getName());
    }

    @Test
    public void returnsNullsWhenNothingIsRecognised() {
        OcrParser.ParseResult result = OcrParser.parse("###\n???");
        assertNull(result.getPowerWatts());
        assertNull(result.getKwhPerDay());
    }

    @Test
    public void acceptsCommaAsDecimalMark() {
        OcrParser.ParseResult result = OcrParser.parse("0,75 kW");
        assertEquals(750.0, result.getPowerWatts(), 0.0001);
        assertTrue(result.getPowerWatts() > 0);
    }
}
