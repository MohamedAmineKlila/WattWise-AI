package com.wattwise.ai;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.wattwise.ai.data.WattWiseDb;
import com.wattwise.ai.data.model.NotificationRecord;
import com.wattwise.ai.notifications.NotificationHelper;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class NotificationCenterActivity extends AppCompatActivity {

    private WattWiseDb db;
    private ListView list;
    private TextView txtEmpty;
    private List<NotificationRecord> items = new java.util.ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_notification_center);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        db = new WattWiseDb(this);
        list = findViewById(R.id.notifList);
        txtEmpty = findViewById(R.id.txtEmpty);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        findViewById(R.id.btnMarkAll).setOnClickListener(v -> {
            db.markAllRead();
            Toast.makeText(this, "All marked as read", Toast.LENGTH_SHORT).show();
            refresh();
        });
        findViewById(R.id.btnClear).setOnClickListener(v -> {
            new AlertDialog.Builder(this)
                .setTitle("Clear all notifications?")
                .setPositiveButton("Clear", (d, w) -> { db.clearNotifications(); refresh(); })
                .setNegativeButton("Cancel", null).show();
        });

        list.setOnItemClickListener((parent, view, position, id) -> {
            NotificationRecord r = items.get(position);
            db.markRead(r.getId());
            refresh();
            Intent i = NotificationHelper.openIntent(this, r);
            startActivity(i);
        });
        list.setOnItemLongClickListener((parent, view, position, id) -> {
            NotificationRecord r = items.get(position);
            new AlertDialog.Builder(this)
                .setTitle("Delete this notification?")
                .setPositiveButton("Delete", (d, w) -> { db.deleteNotification(r.getId()); refresh(); })
                .setNegativeButton("Cancel", null).show();
            return true;
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        refresh();
    }

    private void refresh() {
        items = db.getAllNotifications();
        txtEmpty.setVisibility(items.isEmpty() ? View.VISIBLE : View.GONE);
        list.setAdapter(new ArrayAdapter<String>(this, android.R.layout.simple_list_item_1) {
            @Override public int getCount() { return items.size(); }
            @Override public View getView(int position, View convertView, ViewGroup parent) {
                NotificationRecord r = items.get(position);
                LinearLayout card = new LinearLayout(NotificationCenterActivity.this);
                card.setOrientation(LinearLayout.VERTICAL);
                card.setPadding(dp(12), dp(10), dp(12), dp(10));
                card.setBackgroundColor(getResources().getColor(
                    r.isRead() ? android.R.color.transparent : R.color.surface_light, getTheme()));

                TextView title = new TextView(NotificationCenterActivity.this);
                title.setText((r.isRead() ? "" : "● ") + r.getTitle());
                title.setTextSize(14);
                title.setTypeface(null, android.graphics.Typeface.BOLD);
                card.addView(title);

                TextView msg = new TextView(NotificationCenterActivity.this);
                msg.setText(r.getMessage());
                msg.setTextSize(13);
                card.addView(msg);

                TextView meta = new TextView(NotificationCenterActivity.this);
                meta.setText(r.getCategory().toUpperCase() + "  •  " + formatTime(r.getCreatedAt()));
                meta.setTextSize(11);
                meta.setAlpha(0.6f);
                card.addView(meta);
                return card;
            }
        });
    }

    private String formatTime(long ms) {
        return new SimpleDateFormat("dd/MM HH:mm", Locale.getDefault()).format(new Date(ms));
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (db != null) db.close();
    }
}