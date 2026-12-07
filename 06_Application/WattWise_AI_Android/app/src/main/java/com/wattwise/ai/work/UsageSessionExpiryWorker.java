package com.wattwise.ai.work;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.wattwise.ai.R;
import com.wattwise.ai.data.NotificationPrefs;
import com.wattwise.ai.data.WattWiseDb;
import com.wattwise.ai.data.model.Appliance;
import com.wattwise.ai.data.model.UsageSession;
import com.wattwise.ai.notifications.NotificationChannels;
import com.wattwise.ai.notifications.NotificationHelper;

/**
 * Fires when a usage session reaches its expected duration.
 * Sends a reminder and records it in the notification centre.
 */
public class UsageSessionExpiryWorker extends Worker {

    public static final String KEY_SESSION_ID = "sessionId";

    public UsageSessionExpiryWorker(@NonNull Context context, @NonNull WorkerParameters params) {
        super(context, params);
    }

    @NonNull
    @Override
    public Result doWork() {
        Context ctx = getApplicationContext();
        NotificationPrefs prefs = new NotificationPrefs(ctx);
        if (!prefs.usageEnabled()) return Result.success();

        long sessionId = getInputData().getLong(KEY_SESSION_ID, -1);
        if (sessionId <= 0) return Result.success();

        WattWiseDb db = new WattWiseDb(ctx);
        UsageSession s = null;
        for (UsageSession x : db.getAllSessions()) {
            if (x.getId() == sessionId) { s = x; break; }
        }
        if (s == null) { db.close(); return Result.success(); }
        // only notify if still active
        if (s.getEndedAt() != 0) { db.close(); return Result.success(); }

        Appliance a = db.getApplianceById(s.getApplianceId());
        String name = (a != null) ? a.getName() : "appliance";
        int hours = s.getExpectedMinutes() / 60;
        String dur = (hours > 0) ? (hours + " hour" + (hours > 1 ? "s" : ""))
            : (s.getExpectedMinutes() + " minutes");

        String title = ctx.getString(R.string.notif_usage_title);
        String msg = ctx.getString(R.string.notif_usage_msg, name, dur);

        NotificationHelper.notify(ctx, NotificationChannels.CH_USAGE, "usage",
            title, msg, "appliance", s.getApplianceId(), null);

        db.close();
        return Result.success();
    }
}