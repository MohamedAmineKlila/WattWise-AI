package com.wattwise.ai.work;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.wattwise.ai.R;
import com.wattwise.ai.data.NotificationPrefs;
import com.wattwise.ai.data.RecommendationEngine;
import com.wattwise.ai.data.TariffStore;
import com.wattwise.ai.data.WattWiseDb;
import com.wattwise.ai.data.model.Appliance;
import com.wattwise.ai.notifications.NotificationChannels;
import com.wattwise.ai.notifications.NotificationHelper;

import java.util.List;

/**
 * Periodic worker: sends one personalised energy-saving tip, avoiding
 * duplicates (tracks the last tip key). Only runs if enabled and enough
 * data exists.
 */
public class EnergyTipsWorker extends Worker {

    public EnergyTipsWorker(@NonNull Context context, @NonNull WorkerParameters params) {
        super(context, params);
    }

    @NonNull
    @Override
    public Result doWork() {
        Context ctx = getApplicationContext();
        NotificationPrefs prefs = new NotificationPrefs(ctx);
        if (!prefs.tipsEnabled()) return Result.success();

        long now = System.currentTimeMillis();
        long freqMs = (long) prefs.tipFrequencyDays() * 24L * 60L * 60L * 1000L;
        if (now - prefs.lastTipTime() < freqMs) return Result.success();

        WattWiseDb db = new WattWiseDb(ctx);
        List<Appliance> apps = db.getAllAppliances();
        if (apps.isEmpty()) { db.close(); return Result.success(); }

        List<RecommendationEngine.Recommendation> tips =
            RecommendationEngine.generate(apps, TariffStore.getInstance(ctx).getConfig());
        if (tips.isEmpty()) { db.close(); return Result.success(); }

        // pick the first tip whose key differs from the last one
        RecommendationEngine.Recommendation chosen = null;
        String chosenKey = null;
        for (RecommendationEngine.Recommendation t : tips) {
            String key = t.title;
            if (!key.equals(prefs.lastTipKey())) { chosen = t; chosenKey = key; break; }
        }
        if (chosen == null) { chosen = tips.get(0); chosenKey = chosen.title; }

        String title = ctx.getString(R.string.notif_tip_title);
        String msg = chosen.title + " - " + chosen.detail;

        NotificationHelper.notify(ctx, NotificationChannels.CH_TIPS, "tips",
            title, msg, "", 0, null);

        prefs.setLastTipKey(chosenKey);
        prefs.setLastTipTime(now);
        db.close();
        return Result.success();
    }
}