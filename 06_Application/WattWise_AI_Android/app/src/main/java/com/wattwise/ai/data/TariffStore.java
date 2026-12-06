package com.wattwise.ai.data;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * Stores the STEG tariff configuration in SharedPreferences (tiny key/value
 * storage).
 *
 * Why SharedPreferences? The tariff is just a handful of numbers - using the
 * full database for it would be overkill.
 */
public class TariffStore {

    private static final String PREFS_NAME = "steg_tariff";
    private static final String KEY_FEE = "subscription_fee_tnd";
    private static final String KEY_TRANCHES = "tranches"; // "limit:rate|limit:rate|..."

    private static TariffStore instance;
    private final SharedPreferences prefs;
    private TariffConfig config;

    private TariffStore(Context context) {
        prefs = context.getApplicationContext()
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        config = load();
    }

    /** Called once from WattWiseApplication.onCreate(). */
    public static synchronized TariffStore getInstance(Context context) {
        if (instance == null) {
            instance = new TariffStore(context);
        }
        return instance;
    }

    /** Current configuration (cached, cheap to read on every screen). */
    public TariffConfig getConfig() {
        return config;
    }

    /** Save a new configuration. */
    public void save(TariffConfig newConfig) {
        StringBuilder tranchesRaw = new StringBuilder();
        for (TariffTranche t : newConfig.getTranches()) {
            if (tranchesRaw.length() > 0) {
                tranchesRaw.append("|");
            }
            String limit = t.getLimitKwh() == Double.POSITIVE_INFINITY
                ? "inf" : String.valueOf(t.getLimitKwh());
            tranchesRaw.append(limit).append(":").append(t.getRateTndPerKwh());
        }
        prefs.edit()
            .putFloat(KEY_FEE, (float) newConfig.getSubscriptionFeeTnd())
            .putString(KEY_TRANCHES, tranchesRaw.toString())
            .apply();
        config = newConfig;
    }

    /** Restore default (unconfigured) tariff. */
    public void reset() {
        save(new TariffConfig());
    }

    private TariffConfig load() {
        float fee = prefs.getFloat(KEY_FEE, 0f);
        String raw = prefs.getString(KEY_TRANCHES, null);
        if (raw == null) {
            return new TariffConfig(fee, new java.util.ArrayList<>(java.util.Arrays.asList(
                new TariffTranche(Double.POSITIVE_INFINITY, 0.0)
            )));
        }
        java.util.List<TariffTranche> tranches = new java.util.ArrayList<>();
        for (String entry : raw.split("\\|")) {
            String[] parts = entry.split(":");
            if (parts.length != 2) continue;
            double limit;
            if (parts[0].equals("inf")) {
                limit = Double.POSITIVE_INFINITY;
            } else {
                try {
                    limit = Double.parseDouble(parts[0]);
                } catch (NumberFormatException e) {
                    continue;
                }
            }
            double rate;
            try {
                rate = Double.parseDouble(parts[1]);
            } catch (NumberFormatException e) {
                continue;
            }
            tranches.add(new TariffTranche(limit, rate));
        }
        if (tranches.isEmpty()) {
            tranches.add(new TariffTranche(Double.POSITIVE_INFINITY, 0.0));
        }
        return new TariffConfig(fee, tranches);
    }
}
