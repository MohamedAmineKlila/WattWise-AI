package com.wattwise.ai.notifications;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;
import android.os.Build;

/**
 * Creates the five notification channels once (Android 8+).
 * Safe to call repeatedly.
 */
public final class NotificationChannels {
    public static final String CH_USAGE = "wattwise_usage";
    public static final String CH_SAFETY = "wattwise_safety";
    public static final String CH_MAINT = "wattwise_maintenance";
    public static final String CH_TIPS = "wattwise_tips";
    public static final String CH_BILL = "wattwise_bill";

    private NotificationChannels() {}

    public static void createAll(Context context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return;
        NotificationManager nm = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;

        make(nm, CH_USAGE, "Appliance usage", "Reminders when a usage session reaches its duration");
        make(nm, CH_SAFETY, "Electrical safety", "Potential overload warnings (estimates)");
        make(nm, CH_MAINT, "Maintenance", "Appliance maintenance reminders");
        make(nm, CH_TIPS, "Energy-saving tips", "Personalised energy-saving notifications");
        make(nm, CH_BILL, "Electricity bill", "Monthly bill reminders");
    }

    private static void make(NotificationManager nm, String id, String name, String desc) {
        if (nm.getNotificationChannel(id) != null) return;
        NotificationChannel ch = new NotificationChannel(id, name, NotificationManager.IMPORTANCE_DEFAULT);
        ch.setDescription(desc);
        nm.createNotificationChannel(ch);
    }
}