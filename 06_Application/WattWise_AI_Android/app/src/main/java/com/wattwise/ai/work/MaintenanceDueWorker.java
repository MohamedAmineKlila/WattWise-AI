package com.wattwise.ai.work;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.work.Data;
import androidx.work.OneTimeWorkRequest;
import androidx.work.WorkManager;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.wattwise.ai.R;
import com.wattwise.ai.data.NotificationPrefs;
import com.wattwise.ai.data.WattWiseDb;
import com.wattwise.ai.data.model.Appliance;
import com.wattwise.ai.data.model.MaintenanceReminder;
import com.wattwise.ai.notifications.NotificationChannels;
import com.wattwise.ai.notifications.NotificationHelper;

import java.util.concurrent.TimeUnit;

/**
 * Fires when a maintenance reminder becomes due.
 * Notifies, and if recurring, schedules the next occurrence.
 */
public class MaintenanceDueWorker extends Worker {

    public static final String KEY_REMINDER_ID = "reminderId";

    public MaintenanceDueWorker(@NonNull Context context, @NonNull WorkerParameters params) {
        super(context, params);
    }

    @NonNull
    @Override
    public Result doWork() {
        Context ctx = getApplicationContext();
        NotificationPrefs prefs = new NotificationPrefs(ctx);
        if (!prefs.maintenanceEnabled()) return Result.success();

        long rid = getInputData().getLong(KEY_REMINDER_ID, -1);
        if (rid <= 0) return Result.success();

        WattWiseDb db = new WattWiseDb(ctx);
        MaintenanceReminder r = null;
        for (MaintenanceReminder x : db.getAllMaintenance()) {
            if (x.getId() == rid) { r = x; break; }
        }
        if (r == null || r.isCompleted()) { db.close(); return Result.success(); }

        Appliance a = db.getApplianceById(r.getApplianceId());
        String appName = (a != null) ? a.getName() : "appliance";

        String title = ctx.getString(R.string.notif_maint_title);
        String msg = ctx.getString(R.string.notif_maint_msg, appName, r.getTask());

        NotificationHelper.notify(ctx, NotificationChannels.CH_MAINT, "maintenance",
            title, msg, "appliance", r.getApplianceId(), null);

        // recurring: schedule next occurrence
        if (r.getRepeatDays() > 0) {
            long nextDue = r.getDueDate() + (long) r.getRepeatDays() * 24L * 60L * 60L * 1000L;
            r.setDueDate(nextDue);
            db.updateMaintenance(r);
            schedule(ctx, r.getId(), nextDue);
        }
        db.close();
        return Result.success();
    }

    /** Schedule (or re-schedule) a maintenance reminder. */
    public static void schedule(Context context, long reminderId, long dueDateMillis) {
        long delay = dueDateMillis - System.currentTimeMillis();
        if (delay < 0) delay = 0;
        Data data = new Data.Builder().putLong(KEY_REMINDER_ID, reminderId).build();
        OneTimeWorkRequest req = new OneTimeWorkRequest.Builder(MaintenanceDueWorker.class)
            .setInitialDelay(delay, TimeUnit.MILLISECONDS)
            .setInputData(data)
            .build();
        WorkManager.getInstance(context).enqueueUniqueWork(
            "maint_" + reminderId, androidx.work.ExistingWorkPolicy.REPLACE, req);
    }

    public static void cancel(Context context, long reminderId) {
        WorkManager.getInstance(context).cancelUniqueWork("maint_" + reminderId);
    }
}