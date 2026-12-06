package com.wattwise.ai.work;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.wattwise.ai.R;
import com.wattwise.ai.data.NotificationPrefs;
import com.wattwise.ai.notifications.NotificationChannels;
import com.wattwise.ai.notifications.NotificationHelper;

import java.util.Calendar;

/**
 * Daily worker: sends the monthly bill reminder on the configured day/time,
 * at most once per month.
 */
public class BillReminderWorker extends Worker {

    public BillReminderWorker(@NonNull Context context, @NonNull WorkerParameters params) {
        super(context, params);
    }

    @NonNull
    @Override
    public Result doWork() {
        Context ctx = getApplicationContext();
        NotificationPrefs prefs = new NotificationPrefs(ctx);
        if (!prefs.billEnabled()) return Result.success();

        Calendar now = Calendar.getInstance();
        int day = now.get(Calendar.DAY_OF_MONTH);
        int hour = now.get(Calendar.HOUR_OF_DAY);
        if (day != prefs.billDay()) return Result.success();
        if (hour < prefs.billHour()) return Result.success();

        String monthKey = now.get(Calendar.YEAR) + "-" + (now.get(Calendar.MONTH) + 1);
        if (monthKey.equals(prefs.lastBillMonth())) return Result.success();

        String title = ctx.getString(R.string.notif_bill_title);
        String msg = ctx.getString(R.string.notif_bill_msg);

        NotificationHelper.notify(ctx, NotificationChannels.CH_BILL, "bill",
            title, msg, "bill", 0, null);

        prefs.setLastBillMonth(monthKey);
        return Result.success();
    }
}