package com.wattwise.ai;

import android.app.Application;

import com.wattwise.ai.authentication.AuthStore;
import com.wattwise.ai.data.NotificationPrefs;
import com.wattwise.ai.data.TariffStore;
import com.wattwise.ai.data.WattWiseDb;
import com.wattwise.ai.data.model.MaintenanceReminder;
import com.wattwise.ai.notifications.NotificationChannels;
import com.wattwise.ai.notifications.OverloadNotifier;
import com.wattwise.ai.work.BillReminderWorker;
import com.wattwise.ai.work.EnergyTipsWorker;
import com.wattwise.ai.work.MaintenanceDueWorker;

import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;

import java.util.List;
import java.util.concurrent.TimeUnit;

public class WattWiseApplication extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        TariffStore.getInstance(this);
        AuthStore.getInstance(this);

        NotificationChannels.createAll(this);

        // Schedule recurring workers (idempotent via unique names).
        PeriodicWorkRequest tips = new PeriodicWorkRequest.Builder(
            EnergyTipsWorker.class, 1, TimeUnit.DAYS).build();
        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            "energy_tips", ExistingPeriodicWorkPolicy.KEEP, tips);

        PeriodicWorkRequest bill = new PeriodicWorkRequest.Builder(
            BillReminderWorker.class, 1, TimeUnit.DAYS).build();
        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            "bill_reminder", ExistingPeriodicWorkPolicy.KEEP, bill);

        // Re-schedule pending maintenance reminders.
        WattWiseDb db = new WattWiseDb(this);
        for (MaintenanceReminder r : db.getPendingMaintenance()) {
            MaintenanceDueWorker.schedule(this, r.getId(), r.getDueDate());
        }

        // Overload check on start.
        OverloadNotifier.checkAll(this);

        db.close();
    }
}