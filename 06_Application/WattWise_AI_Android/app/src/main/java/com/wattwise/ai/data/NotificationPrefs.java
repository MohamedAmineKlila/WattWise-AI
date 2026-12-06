package com.wattwise.ai.data;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * Notification settings stored in SharedPreferences (simple, beginner style).
 * Defaults: all categories enabled, tips every 7 days, bill reminder on day 1 at 09:00.
 */
public class NotificationPrefs {
    private static final String PREF = "wattwise_notifications";
    private final SharedPreferences sp;

    public NotificationPrefs(Context context) {
        sp = context.getSharedPreferences(PREF, Context.MODE_PRIVATE);
    }

    private boolean b(String k, boolean d) { return sp.getBoolean(k, d); }
    private void sb(String k, boolean v) { sp.edit().putBoolean(k, v).apply(); }
    private int i(String k, int d) { return sp.getInt(k, d); }
    private void si(String k, int v) { sp.edit().putInt(k, v).apply(); }

    public boolean usageEnabled() { return b("usage", true); }
    public void setUsageEnabled(boolean v) { sb("usage", v); }

    public boolean safetyEnabled() { return b("safety", true); }
    public void setSafetyEnabled(boolean v) { sb("safety", v); }

    public boolean maintenanceEnabled() { return b("maintenance", true); }
    public void setMaintenanceEnabled(boolean v) { sb("maintenance", v); }

    public boolean tipsEnabled() { return b("tips", true); }
    public void setTipsEnabled(boolean v) { sb("tips", v); }

    public boolean billEnabled() { return b("bill", true); }
    public void setBillEnabled(boolean v) { sb("bill", v); }

    public int tipFrequencyDays() { return i("tipFreqDays", 7); }
    public void setTipFrequencyDays(int v) { si("tipFreqDays", v); }

    public int billDay() { return i("billDay", 1); }
    public void setBillDay(int v) { si("billDay", v); }

    public int billHour() { return i("billHour", 9); }
    public void setBillHour(int v) { si("billHour", v); }

    public int billMinute() { return i("billMinute", 0); }
    public void setBillMinute(int v) { si("billMinute", v); }

    public String lastTipKey() { return sp.getString("lastTipKey", ""); }
    public void setLastTipKey(String v) { sp.edit().putString("lastTipKey", v).apply(); }

    public long lastTipTime() { return sp.getLong("lastTipTime", 0); }
    public void setLastTipTime(long v) { sp.edit().putLong("lastTipTime", v).apply(); }

    public String lastBillMonth() { return sp.getString("lastBillMonth", ""); }
    public void setLastBillMonth(String v) { sp.edit().putString("lastBillMonth", v).apply(); }
}