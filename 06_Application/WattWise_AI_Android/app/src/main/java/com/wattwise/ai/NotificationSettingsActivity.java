package com.wattwise.ai;

import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import android.view.View;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.wattwise.ai.data.NotificationPrefs;
import com.wattwise.ai.work.BillReminderWorker;
import com.wattwise.ai.work.EnergyTipsWorker;

import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;

import java.util.concurrent.TimeUnit;

public class NotificationSettingsActivity extends AppCompatActivity {

    private NotificationPrefs prefs;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_notification_settings);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        prefs = new NotificationPrefs(this);

        CheckBox cbUsage = findViewById(R.id.cbUsage);
        CheckBox cbSafety = findViewById(R.id.cbSafety);
        CheckBox cbMaint = findViewById(R.id.cbMaint);
        CheckBox cbTips = findViewById(R.id.cbTips);
        CheckBox cbBill = findViewById(R.id.cbBill);

        cbUsage.setChecked(prefs.usageEnabled());
        cbSafety.setChecked(prefs.safetyEnabled());
        cbMaint.setChecked(prefs.maintenanceEnabled());
        cbTips.setChecked(prefs.tipsEnabled());
        cbBill.setChecked(prefs.billEnabled());

        cbUsage.setOnCheckedChangeListener((b, v) -> prefs.setUsageEnabled(v));
        cbSafety.setOnCheckedChangeListener((b, v) -> prefs.setSafetyEnabled(v));
        cbMaint.setOnCheckedChangeListener((b, v) -> prefs.setMaintenanceEnabled(v));
        cbTips.setOnCheckedChangeListener((b, v) -> prefs.setTipsEnabled(v));
        cbBill.setOnCheckedChangeListener((b, v) -> prefs.setBillEnabled(v));

        // tip frequency
        Spinner spFreq = findViewById(R.id.spTipFreq);
        String[] freqs = {"3 days", "7 days", "14 days", "30 days"};
        int[] freqVals = {3, 7, 14, 30};
        spFreq.setAdapter(new android.widget.ArrayAdapter<>(this,
            android.R.layout.simple_spinner_dropdown_item, freqs));
        int cur = prefs.tipFrequencyDays();
        int sel = 1;
        for (int i = 0; i < freqVals.length; i++) if (freqVals[i] == cur) sel = i;
        spFreq.setSelection(sel);
        spFreq.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(android.widget.AdapterView<?> p, View v, int pos, long id) {
                prefs.setTipFrequencyDays(freqVals[pos]);
            }
            @Override public void onNothingSelected(android.widget.AdapterView<?> p) {}
        });

        EditText etDay = findViewById(R.id.etBillDay);
        EditText etHour = findViewById(R.id.etBillHour);
        etDay.setText(String.valueOf(prefs.billDay()));
        etHour.setText(String.valueOf(prefs.billHour()));
        findViewById(R.id.btnSaveBill).setOnClickListener(v -> {
            try {
                int d = Integer.parseInt(etDay.getText().toString().trim());
                int h = Integer.parseInt(etHour.getText().toString().trim());
                if (d < 1 || d > 31) { Toast.makeText(this, "Day 1-31", Toast.LENGTH_SHORT).show(); return; }
                if (h < 0 || h > 23) { Toast.makeText(this, "Hour 0-23", Toast.LENGTH_SHORT).show(); return; }
                prefs.setBillDay(d);
                prefs.setBillHour(h);
                Toast.makeText(this, "Saved", Toast.LENGTH_SHORT).show();
            } catch (Exception e) {
                Toast.makeText(this, "Invalid number", Toast.LENGTH_SHORT).show();
            }
        });

        // permission explanation
        TextView txtPerm = findViewById(R.id.txtPerm);
        txtPerm.setText("Android 13+ requires notification permission. If notifications do not appear, enable them in system settings.");

        findViewById(R.id.btnOpenSettings).setOnClickListener(v -> {
            Intent i = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
            i.setData(Uri.parse("package:" + getPackageName()));
            startActivity(i);
        });

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
    }
}