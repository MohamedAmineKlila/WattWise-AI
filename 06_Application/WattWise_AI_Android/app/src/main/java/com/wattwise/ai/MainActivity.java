package com.wattwise.ai;

import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.wattwise.ai.authentication.AuthStore;
import com.wattwise.ai.data.BillCalculator;
import com.wattwise.ai.data.EnergyCalculator;
import com.wattwise.ai.data.TariffConfig;
import com.wattwise.ai.data.TariffStore;
import com.wattwise.ai.data.WattWiseDb;
import com.wattwise.ai.data.model.Appliance;
import com.wattwise.ai.data.model.HomeRoom;

import java.util.List;

/**
 * HOME (launcher).
 *
 * If nobody is signed in, we go to the Welcome screen (demo mode stores
 * the session locally, see AuthStore). Otherwise this screen shows the
 * stats, the quick actions (AI features, estimator, circuits, settings)
 * and the ROOM CARDS - each card opens the room detail screen.
 */
public class MainActivity extends AppCompatActivity {

    private static final int REQUEST_ADMIN = 100;

    private AuthStore auth;
    private WattWiseDb db;
    private TariffStore tariffStore;

    private TextView txtStatConsumption;
    private TextView txtStatBill;
    private TextView txtEmpty;
    private TextView txtUnreadBadge;
    private ListView roomsList;
    private Button btnAdmin;
    private ActivityResultLauncher<String> notifPermLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        auth = AuthStore.getInstance(this);
        db = new WattWiseDb(this);
        tariffStore = TariffStore.getInstance(this);

        notifPermLauncher = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(), granted -> { /* no-op */ });
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
                notifPermLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS);
            }
        }

        // Not signed in -> Welcome (demo mode, no backend).
        if (!auth.isLoggedIn()) {
            startActivity(new Intent(this, WelcomeActivity.class));
            finish();
            return;
        }

        txtStatConsumption = findViewById(R.id.txtStatConsumption);
        txtStatBill = findViewById(R.id.txtStatBill);
        txtEmpty = findViewById(R.id.txtEmpty);
        txtUnreadBadge = findViewById(R.id.txtUnreadBadge);
        roomsList = findViewById(R.id.roomsList);
        btnAdmin = findViewById(R.id.btnAdmin);

        findViewById(R.id.btnNotifications).setOnClickListener(v ->
            startActivity(new Intent(this, NotificationCenterActivity.class)));

        // Admin sees the extra Administration screen (role-based point of view).
        if (AuthStore.ROLE_ADMIN.equals(auth.getCurrentRole())) {
            btnAdmin.setVisibility(View.VISIBLE);
        }

        // ---- Top bar ----
        findViewById(R.id.btnLogout).setOnClickListener(v -> logout());

        // ---- Quick actions (AI features + tools) ----
        findViewById(R.id.btnEstimator).setOnClickListener(v ->
            startActivity(new Intent(this, EstimatorActivity.class)));
        findViewById(R.id.btnAssistant).setOnClickListener(v ->
            startActivity(new Intent(this, AssistantActivity.class)));
        findViewById(R.id.btnRecommendations).setOnClickListener(v ->
            startActivity(new Intent(this, RecommendationsActivity.class)));
        findViewById(R.id.btnManual).setOnClickListener(v ->
            startActivity(new Intent(this, ManualActivity.class)));
        findViewById(R.id.btnBill).setOnClickListener(v ->
            startActivity(new Intent(this, BillActivity.class)));
        findViewById(R.id.btnCircuits).setOnClickListener(v ->
            startActivity(new Intent(this, CircuitsActivity.class)));
        findViewById(R.id.btnSettings).setOnClickListener(v ->
            startActivity(new Intent(this, SettingsActivity.class)));
        btnAdmin.setOnClickListener(v ->
            startActivityForResult(new Intent(this, AdminActivity.class), REQUEST_ADMIN));

        // ---- Add room ----
        findViewById(R.id.btnAddRoom).setOnClickListener(v -> showAddRoomDialog());
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (auth.isLoggedIn()) {
            refresh();
        }
    }

    /** Refreshes the stats and the room cards from the SQLite database. */
    private void refresh() {
        List<HomeRoom> rooms = db.getAllRooms();
        List<Appliance> appliances = db.getAllAppliances();
        TariffConfig tariff = tariffStore.getConfig();

        double totalKwh = EnergyCalculator.homeMonthlyKwh(appliances);
        double bill = BillCalculator.estimateBillTnd(totalKwh, tariff);
        txtStatConsumption.setText(getString(R.string.kwh_value,
            EnergyCalculator.formatKwh(totalKwh)));
        txtStatBill.setText(tariff.isConfigured()
            ? BillCalculator.formatTnd(bill) + " " + getString(R.string.tnd_per_month)
            : getString(R.string.unit_not_configured));

        txtEmpty.setVisibility(rooms.isEmpty() ? View.VISIBLE : View.GONE);

        int unread = db.unreadCount();
        if (unread > 0) {
            txtUnreadBadge.setVisibility(View.VISIBLE);
            txtUnreadBadge.setText(String.valueOf(unread));
        } else {
            txtUnreadBadge.setVisibility(View.GONE);
        }
        roomsList.setAdapter(new ArrayAdapter<String>(this, android.R.layout.simple_list_item_1) {
            @Override
            public int getCount() {
                return rooms.size();
            }

            @Override
            public View getView(int position, View convertView, ViewGroup parent) {
                return createRoomCard(rooms.get(position), appliances);
            }
        });
    }

    /** One room card: name, appliance count and monthly kWh (LAB card style). */
    private View createRoomCard(HomeRoom room, List<Appliance> allAppliances) {
        List<Appliance> inRoom = new java.util.ArrayList<>();
        for (Appliance a : allAppliances) {
            if (a.getRoomId() == room.getId()) {
                inRoom.add(a);
            }
        }
        double kwh = EnergyCalculator.roomMonthlyKwh(inRoom);

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackgroundColor(getResources().getColor(R.color.surface_light, getTheme()));
        card.setPadding(dp(16), dp(16), dp(16), dp(16));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        params.setMargins(0, 0, 0, dp(8));
        card.setLayoutParams(params);

        TextView name = new TextView(this);
        name.setText(room.getName());
        name.setTextSize(16);
        name.setTypeface(null, android.graphics.Typeface.BOLD);
        name.setTextColor(getResources().getColor(R.color.primary_light, getTheme()));
        card.addView(name);

        TextView summary = new TextView(this);
        summary.setText(getString(R.string.room_card_summary, inRoom.size(),
            EnergyCalculator.formatKwh(kwh)));
        summary.setTextSize(13);
        summary.setTextColor(getResources().getColor(R.color.on_primary_light, getTheme()));
        summary.setAlpha(0.7f);
        card.addView(summary);

        card.setOnClickListener(v -> {
            Intent i = new Intent(MainActivity.this, RoomDetailActivity.class);
            i.putExtra("roomId", room.getId());
            startActivity(i);
        });
        return card;
    }

    /** Adds a room (dialog with a name field), like the labs do. */
    private void showAddRoomDialog() {
        EditText input = new EditText(this);
        input.setHint(getString(R.string.room_name));
        input.setSingleLine(true);
        LinearLayout wrapper = new LinearLayout(this);
        wrapper.setPadding(dp(24), dp(8), dp(24), 0);
        wrapper.addView(input, new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        new AlertDialog.Builder(this)
            .setTitle(getString(R.string.add_room))
            .setView(wrapper)
            .setPositiveButton(getString(R.string.save), (d, w) -> {
                String name = input.getText().toString().trim();
                if (name.isEmpty()) {
                    Toast.makeText(this, getString(R.string.error_name_required),
                        Toast.LENGTH_SHORT).show();
                    return;
                }
                db.insertRoom(name);
                Toast.makeText(this, getString(R.string.toast_room_added),
                    Toast.LENGTH_SHORT).show();
                refresh();
            })
            .setNegativeButton(getString(R.string.cancel), null)
            .show();
    }

    private void logout() {
        auth.logout();
        Toast.makeText(this, getString(R.string.info_logged_out), Toast.LENGTH_SHORT).show();
        startActivity(new Intent(this, WelcomeActivity.class));
        finish();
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
