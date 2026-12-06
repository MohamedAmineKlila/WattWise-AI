package com.wattwise.ai.data;

import java.util.ArrayList;
import java.util.List;

/**
 * The STEG tariff configuration used by the bill estimator.
 *
 * IMPORTANT - HONESTY RULE FOR THIS PROJECT:
 * We do NOT ship official STEG prices, because verified rates change over time
 * and must be taken from an official source (STEG bill / STEG website).
 * All rates start at 0.0 and the app clearly shows
 * "Tariff not configured - enter verified STEG rates" until the team or the
 * user fills in real values.
 *
 * Structure modelled (progressive tranches, like income tax):
 *   bill = subscription fee
 *        + kWh in tranche 1 x rate 1
 *        + kWh in tranche 2 x rate 2
 *        + ...
 * Each tranche has a cumulative upper limit (kWh). The LAST tranche is
 * unlimited, so any consumption is always priced.
 *
 * All values are in TND (Tunisian Dinar).
 */
public class TariffConfig {
    /** Default tariff: no fee, one unlimited tranche with rate 0. */
    public static final TariffConfig DEFAULT = new TariffConfig(0.0, new ArrayList<>(java.util.Arrays.asList(
        new TariffTranche(Double.POSITIVE_INFINITY, 0.0)
    )));

    private double subscriptionFeeTnd;
    private List<TariffTranche> tranches;

    public TariffConfig() {
        this(0.0, new ArrayList<>(java.util.Arrays.asList(
            new TariffTranche(Double.POSITIVE_INFINITY, 0.0)
        )));
    }

    public TariffConfig(double subscriptionFeeTnd, List<TariffTranche> tranches) {
        this.subscriptionFeeTnd = subscriptionFeeTnd;
        this.tranches = tranches;
    }

    /** TRUE as soon as at least one rate has been entered. */
    public boolean isConfigured() {
        for (TariffTranche t : tranches) {
            if (t.rateTndPerKwh > 0.0) return true;
        }
        return false;
    }

    public double getSubscriptionFeeTnd() {
        return subscriptionFeeTnd;
    }

    public void setSubscriptionFeeTnd(double subscriptionFeeTnd) {
        this.subscriptionFeeTnd = subscriptionFeeTnd;
    }

    public List<TariffTranche> getTranches() {
        return tranches;
    }

    public void setTranches(List<TariffTranche> tranches) {
        this.tranches = tranches;
    }
}
