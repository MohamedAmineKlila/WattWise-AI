package com.wattwise.ai.data;

import com.wattwise.ai.data.model.Appliance;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * APPLIANCE SEARCH PATH  (registration path 3 of 3)
 *
 * A tiny built-in catalogue of common appliances, used by the search box
 * on the appliance form: the user types "fridge" and picks a match, which
 * prefills the form.
 *
 * HONESTY RULE: the power values are TYPICAL values for common models,
 * clearly presented as suggestions to review before saving - they are
 * never presented as the real specifications of the user's appliance.
 * For exact values the user should read the label (Scanner) or the
 * manual (Appliance Guide).
 */
public class ApplianceCatalog {

    /** One entry of the built-in catalogue. */
    public static class Entry {
        public final String name;
        public final String category;
        public final double powerWatts;
        public final double hoursPerDay;

        public Entry(String name, String category, double powerWatts, double hoursPerDay) {
            this.name = name;
            this.category = category;
            this.powerWatts = powerWatts;
            this.hoursPerDay = hoursPerDay;
        }
    }

    private static final Entry[] CATALOG = {
        new Entry("Refrigerator", "Cooling", 150.0, 24.0),
        new Entry("Chest freezer", "Cooling", 120.0, 24.0),
        new Entry("Air conditioner", "Cooling", 1500.0, 8.0),
        new Entry("Washing machine", "Laundry", 2000.0, 1.0),
        new Entry("Tumble dryer", "Laundry", 2500.0, 1.0),
        new Entry("Clothes iron", "Laundry", 1800.0, 0.5),
        new Entry("Dishwasher", "Kitchen", 1800.0, 1.0),
        new Entry("Electric kettle", "Kitchen", 2000.0, 0.3),
        new Entry("Microwave", "Kitchen", 900.0, 0.5),
        new Entry("Electric oven", "Kitchen", 2500.0, 1.0),
        new Entry("Coffee machine", "Kitchen", 900.0, 0.3),
        new Entry("Television", "Entertainment", 100.0, 5.0),
        new Entry("Desktop computer", "Entertainment", 200.0, 8.0),
        new Entry("Game console", "Entertainment", 150.0, 3.0),
        new Entry("Wi-Fi router", "Entertainment", 10.0, 24.0),
        new Entry("Electric heater", "Heating", 2000.0, 4.0),
        new Entry("Water heater", "Heating", 2000.0, 2.0),
        new Entry("LED light bulb", "Lighting", 10.0, 6.0),
        new Entry("Vacuum cleaner", "Other", 1400.0, 0.5),
    };

    /** All catalogue entries. */
    public static List<Entry> all() {
        List<Entry> out = new ArrayList<>();
        for (Entry e : CATALOG) {
            out.add(e);
        }
        return out;
    }

    /** Entries whose name contains the query (case-insensitive). */
    public static List<Entry> search(String query) {
        String q = query == null ? "" : query.trim().toLowerCase(Locale.US);
        List<Entry> out = new ArrayList<>();
        if (q.isEmpty()) {
            return all();
        }
        for (Entry e : CATALOG) {
            if (e.name.toLowerCase(Locale.US).contains(q)
                || e.category.toLowerCase(Locale.US).contains(q)) {
                out.add(e);
            }
        }
        return out;
    }

    /** Turns a catalogue entry into an Appliance ready for the review form. */
    public static Appliance toAppliance(Entry entry) {
        Appliance a = new Appliance();
        a.setName(entry.name);
        a.setCategory(entry.category);
        a.setPowerWatts(entry.powerWatts);
        a.setHoursPerDay(entry.hoursPerDay);
        a.setDaysPerMonth(30.0);
        return a;
    }
}
