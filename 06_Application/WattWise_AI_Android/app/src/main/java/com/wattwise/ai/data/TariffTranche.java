package com.wattwise.ai.data;

/**
 * One progressive tranche of the STEG tariff:
 *   - limitKwh: cumulative upper limit of this tranche in kWh
 *              (the last tranche uses Double.POSITIVE_INFINITY = unlimited)
 *   - rateTndPerKwh: price of ONE kWh inside this tranche, in TND
 */
public class TariffTranche {
    public final double limitKwh;
    public final double rateTndPerKwh;

    public TariffTranche() {
        this(Double.POSITIVE_INFINITY, 0.0);
    }

    public TariffTranche(double limitKwh, double rateTndPerKwh) {
        this.limitKwh = limitKwh;
        this.rateTndPerKwh = rateTndPerKwh;
    }

    public double getLimitKwh() {
        return limitKwh;
    }

    public double getRateTndPerKwh() {
        return rateTndPerKwh;
    }
}
