package com.wattwise.ai.data;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Very small text parser for OCR results (kept pure so it can be unit-tested).
 *
 * It looks for patterns that commonly appear on appliance labels, for example:
 *
 *   "BOSCH WAT28400  1500 W   0.75 kWh/24h"
 *   "Puissance nominale: 60W"
 *   "Consommation: 120 kWh/an"
 *
 * Everything it finds is only a SUGGESTION: the user reviews and corrects
 * the values before saving (OCR is never 100% reliable).
 */
public class OcrParser {

    /** Result of one OCR pass: the suggestions to show in the review form. */
    public static class ParseResult {
        public final String name;
        public final Double powerWatts;
        public final Double kwhPerDay;

        public ParseResult(String name, Double powerWatts, Double kwhPerDay) {
            this.name = name;
            this.powerWatts = powerWatts;
            this.kwhPerDay = kwhPerDay;
        }

        public String getName() {
            return name;
        }

        public Double getPowerWatts() {
            return powerWatts;
        }

        public Double getKwhPerDay() {
            return kwhPerDay;
        }
    }

    private static final Pattern KW_PATTERN =
        Pattern.compile("(\\d+(?:\\.\\d+)?)\\s*kW", Pattern.CASE_INSENSITIVE);
    private static final Pattern W_PATTERN =
        Pattern.compile("(\\d+(?:\\.\\d+)?)\\s*W(?![hH])", Pattern.CASE_INSENSITIVE);
    private static final Pattern KWH_PER_DAY_PATTERN =
        Pattern.compile("(\\d+(?:\\.\\d+)?)\\s*kWh\\s*/\\s*24\\s*h", Pattern.CASE_INSENSITIVE);
    private static final Pattern KWH_PER_YEAR_PATTERN =
        Pattern.compile("(\\d+(?:\\.\\d+)?)\\s*kWh\\s*/\\s*(?:an|year|yr|a)\\b", Pattern.CASE_INSENSITIVE);

    /** Parses the raw OCR text into suggestions (name / power / daily kWh). */
    public static ParseResult parse(String rawText) {
        String text = rawText.replace(',', '.');
        return new ParseResult(
            suggestName(text),
            parsePower(text),
            parseKwhPerDay(text)
        );
    }

    /** First line that contains at least 2 letters (skips barcodes / logos). */
    public static String suggestName(String rawText) {
        for (String line : rawText.split("\\n")) {
            String trimmed = line.trim();
            if (trimmed.length() >= 2 && trimmed.length() <= 40 && countLetters(trimmed) >= 2) {
                return trimmed;
            }
        }
        return "";
    }

    private static int countLetters(String line) {
        int count = 0;
        for (int i = 0; i < line.length(); i++) {
            if (Character.isLetter(line.charAt(i))) count++;
        }
        return count;
    }

    /** Finds "1500 W", "750W", "0.75 kW" ... (ignores "Wh" and "kWh"). */
    public static Double parsePower(String text) {
        Matcher kw = KW_PATTERN.matcher(text);
        if (kw.find()) {
            try {
                double value = Double.parseDouble(kw.group(1));
                if (value > 0) {
                    return value * 1000.0;
                }
            } catch (NumberFormatException ignored) {
                // not a number -> keep looking
            }
        }
        Matcher w = W_PATTERN.matcher(text);
        if (w.find()) {
            try {
                double value = Double.parseDouble(w.group(1));
                if (value >= 1.0 && value <= 50000.0) {
                    return value;
                }
            } catch (NumberFormatException ignored) {
                // not a number -> no power found
            }
        }
        return null;
    }

    /**
     * Finds "0.95 kWh/24h" (fridge/freezer labels) or "120 kWh/an" / "kWh/year".
     * Yearly values are converted to a daily value ( / 365 ).
     */
    public static Double parseKwhPerDay(String text) {
        Matcher perDay = KWH_PER_DAY_PATTERN.matcher(text);
        if (perDay.find()) {
            try {
                double value = Double.parseDouble(perDay.group(1));
                if (value > 0) {
                    return value;
                }
            } catch (NumberFormatException ignored) {
                // not a number -> keep looking
            }
        }
        Matcher perYear = KWH_PER_YEAR_PATTERN.matcher(text);
        if (perYear.find()) {
            try {
                double value = Double.parseDouble(perYear.group(1));
                if (value > 0) {
                    return value / 365.0;
                }
            } catch (NumberFormatException ignored) {
                // not a number -> no daily value
            }
        }
        return null;
    }
}
