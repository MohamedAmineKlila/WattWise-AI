package com.wattwise.ai.notifications;

import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;

import androidx.core.app.NotificationCompat;

import com.wattwise.ai.ApplianceFormActivity;
import com.wattwise.ai.BillActivity;
import com.wattwise.ai.CircuitsActivity;
import com.wattwise.ai.MainActivity;
import com.wattwise.ai.MaintenanceActivity;
import com.wattwise.ai.RecommendationsActivity;
import com.wattwise.ai.data.WattWiseDb;
import com.wattwise.ai.data.model.NotificationRecord;

/**
 * Builds and posts a system notification, and records it in the
 * notification centre. Also provides the intent to open on tap.
 */
public final class NotificationHelper {

    private NotificationHelper() {}

    public static final String EXTRA_OPEN = "extra_open_screen";
    public static final String EXTRA_APPLIANCE_ID = "extra_appliance_id";
    public static final String EXTRA_CIRCUIT_ID = "extra_circuit_id";

    /** Post a notification and store it in the centre. Returns the record id. */
    public static long notify(Context context, String channel, String category,
                              String title, String message, String relatedType, long relatedId,
                              Intent openIntent) {
        WattWiseDb db = new WattWiseDb(context);
        long recId = db.insertNotification(category, title, message, relatedType, relatedId);
        db.close();

        Intent i = (openIntent != null) ? openIntent : new Intent(context, MainActivity.class);
        i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        i.putExtra("notifId", recId);
        PendingIntent pi = PendingIntent.getActivity(context, (int) recId, i,
            PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        NotificationCompat.Builder b = new NotificationCompat.Builder(context, channel)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(new NotificationCompat.BigTextStyle().bigText(message))
            .setAutoCancel(true)
            .setContentIntent(pi);

        NotificationManager nm = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm != null) {
            nm.notify((int) recId, b.build());
        }
        return recId;
    }

    /** Intent to open when tapping a notification record. */
    public static Intent openIntent(Context context, NotificationRecord r) {
        if (r == null) return new Intent(context, MainActivity.class);
        String t = r.getRelatedType() == null ? "" : r.getRelatedType();
        if ("appliance".equals(t) && r.getRelatedId() > 0) {
            Intent i = new Intent(context, ApplianceFormActivity.class);
            i.putExtra("applianceId", r.getRelatedId());
            return i;
        }
        if ("circuit".equals(t)) {
            return new Intent(context, CircuitsActivity.class);
        }
        if ("bill".equals(t)) {
            return new Intent(context, BillActivity.class);
        }
        switch (r.getCategory()) {
            case "tips":
                return new Intent(context, RecommendationsActivity.class);
            case "maintenance":
                return new Intent(context, MaintenanceActivity.class);
            case "safety":
                return new Intent(context, CircuitsActivity.class);
            case "usage":
                if (r.getRelatedId() > 0) {
                    Intent i = new Intent(context, ApplianceFormActivity.class);
                    i.putExtra("applianceId", r.getRelatedId());
                    return i;
                }
                return new Intent(context, MainActivity.class);
            case "bill":
                return new Intent(context, BillActivity.class);
            default:
                return new Intent(context, MainActivity.class);
        }
    }
}