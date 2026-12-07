package com.wattwise.ai.notifications;

import android.content.Context;

import com.wattwise.ai.R;
import com.wattwise.ai.data.CircuitCalculator;
import com.wattwise.ai.data.NotificationPrefs;
import com.wattwise.ai.data.WattWiseDb;
import com.wattwise.ai.data.model.Appliance;

import java.util.List;
import java.util.Locale;

/**
 * Checks one circuit for a potential overload and notifies ONCE when the
 * circuit first enters the warning state. Resets when it returns to safe,
 * so a later overload can notify again.
 */
public final class OverloadNotifier {

    private OverloadNotifier() {}

    public static void check(Context context, WattWiseDb db, WattWiseDb.Circuit circuit) {
        NotificationPrefs prefs = new NotificationPrefs(context);
        if (!prefs.safetyEnabled()) return;

        List<Appliance> assigned = db.getAppliancesOfCircuit(circuit);
        double totalW = CircuitCalculator.totalWatts(assigned);
        double amps = CircuitCalculator.currentAmps(totalW, circuit.getVoltage());
        boolean overloaded = CircuitCalculator.isOverloaded(amps, circuit.getBreakerRatingA());

        boolean wasNotified = db.getOverloadNotified(circuit.getId());

        if (overloaded && !wasNotified) {
            String title = context.getString(R.string.notif_overload_title);
            String msg = context.getString(R.string.notif_overload_msg, circuit.getName(),
                String.format(Locale.US, "%.1f", amps),
                String.format(Locale.US, "%.1f", circuit.getBreakerRatingA()));
            NotificationHelper.notify(context, NotificationChannels.CH_SAFETY, "safety",
                title, msg, "circuit", circuit.getId(), null);
            db.setOverloadNotified(circuit.getId(), true);
        } else if (!overloaded && wasNotified) {
            db.setOverloadNotified(circuit.getId(), false);
        }
    }

    /** Check every circuit (used on app start and after appliance changes). */
    public static void checkAll(Context context) {
        WattWiseDb db = new WattWiseDb(context);
        for (WattWiseDb.Circuit c : db.getAllCircuits()) {
            check(context, db, c);
        }
        db.close();
    }
}