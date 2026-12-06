package com.wattwise.ai;

import android.content.Intent;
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
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.wattwise.ai.data.EnergyCalculator;
import com.wattwise.ai.data.WattWiseDb;
import com.wattwise.ai.data.model.Appliance;
import com.wattwise.ai.data.model.HomeRoom;

import java.util.List;

/**
 * ROOM DETAIL: the appliances of one room as cards (name, power, hours,
 * monthly kWh) with edit / delete, plus the room rename and delete
 * actions. "Add appliance" opens the appliance form (manual path).
 */
public class RoomDetailActivity extends AppCompatActivity {

    private WattWiseDb db;
    private long roomId;
    private HomeRoom room;
    private List<Appliance> appliances;

    private TextView txtRoomName;
    private TextView txtRoomConsumption;
    private TextView txtEmpty;
    private ListView appliancesList;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_room_detail);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        db = new WattWiseDb(this);
        roomId = getIntent().getLongExtra("roomId", -1);

        txtRoomName = findViewById(R.id.txtRoomName);
        txtRoomConsumption = findViewById(R.id.txtRoomConsumption);
        txtEmpty = findViewById(R.id.txtEmpty);
        appliancesList = findViewById(R.id.appliancesList);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        findViewById(R.id.btnAddAppliance).setOnClickListener(v -> {
            Intent i = new Intent(this, ApplianceFormActivity.class);
            i.putExtra("roomId", roomId);
            startActivity(i);
        });
        findViewById(R.id.btnEditRoom).setOnClickListener(v -> showRenameDialog());
        findViewById(R.id.btnDeleteRoom).setOnClickListener(v -> confirmDeleteRoom());
    }

    @Override
    protected void onResume() {
        super.onResume();
        refresh();
    }

    private void refresh() {
        // Reload the room (it may have been renamed or deleted elsewhere).
        room = null;
        for (HomeRoom r : db.getAllRooms()) {
            if (r.getId() == roomId) {
                room = r;
            }
        }
        if (room == null) {
            finish(); // deleted elsewhere
            return;
        }
        txtRoomName.setText(room.getName());
        appliances = db.getAppliancesByRoom(roomId);

        double kwh = EnergyCalculator.roomMonthlyKwh(appliances);
        txtRoomConsumption.setText(getString(R.string.room_consumption) + ": "
            + getString(R.string.kwh_value, EnergyCalculator.formatKwh(kwh))
            + "  •  " + getString(R.string.appliance_count, appliances.size()));

        txtEmpty.setVisibility(appliances.isEmpty() ? View.VISIBLE : View.GONE);
        appliancesList.setAdapter(new ArrayAdapter<String>(this, android.R.layout.simple_list_item_1) {
            @Override
            public int getCount() {
                return appliances.size();
            }

            @Override
            public View getView(int position, View convertView, ViewGroup parent) {
                return createApplianceCard(appliances.get(position));
            }
        });
    }

    /** One appliance card with Edit / Delete buttons (LAB card style). */
    private View createApplianceCard(Appliance a) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackgroundColor(getResources().getColor(R.color.surface_light, getTheme()));
        card.setPadding(dp(16), dp(16), dp(16), dp(16));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        params.setMargins(0, 0, 0, dp(8));
        card.setLayoutParams(params);

        TextView name = new TextView(this);
        name.setText(a.getName());
        name.setTextSize(16);
        name.setTypeface(null, android.graphics.Typeface.BOLD);
        name.setTextColor(getResources().getColor(R.color.primary_light, getTheme()));
        card.addView(name);

        TextView details = new TextView(this);
        if (EnergyCalculator.useLabelMode(a)) {
            details.setText(getString(R.string.appliance_label_mode,
                String.valueOf(a.getLabelKwhPerDay())));
        } else {
            details.setText(getString(R.string.appliance_power_mode,
                String.valueOf(a.getPowerWatts()),
                String.valueOf(a.getHoursPerDay()),
                String.valueOf(a.getDaysPerMonth())));
        }
        details.setTextSize(13);
        details.setTextColor(getResources().getColor(R.color.on_primary_light, getTheme()));
        details.setAlpha(0.7f);
        card.addView(details);

        TextView consumption = new TextView(this);
        consumption.setText(getString(R.string.kwh_per_month,
            EnergyCalculator.formatKwh(EnergyCalculator.monthlyKwh(a)))
            + "  •  " + getString(R.string.per_month));
        consumption.setTextSize(13);
        card.addView(consumption);

        LinearLayout buttons = new LinearLayout(this);
        buttons.setOrientation(LinearLayout.HORIZONTAL);
        buttons.setPadding(0, dp(8), 0, 0);

        Button btnEdit = new Button(this);
        btnEdit.setText(getString(R.string.edit_appliance));
        btnEdit.setAllCaps(false);
        buttons.addView(btnEdit, new LinearLayout.LayoutParams(
            0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));

        Button btnDelete = new Button(this);
        btnDelete.setText(getString(R.string.delete));
        btnDelete.setAllCaps(false);
        btnDelete.setTextColor(getResources().getColor(R.color.error_light, getTheme()));
        buttons.addView(btnDelete, new LinearLayout.LayoutParams(
            0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));

        card.addView(buttons);

        btnEdit.setOnClickListener(v -> {
            Intent i = new Intent(RoomDetailActivity.this, ApplianceFormActivity.class);
            i.putExtra("applianceId", a.getId());
            startActivity(i);
        });
        btnDelete.setOnClickListener(v -> confirmDeleteAppliance(a));
        return card;
    }

    private void confirmDeleteAppliance(Appliance a) {
        new AlertDialog.Builder(this)
            .setTitle(getString(R.string.delete_appliance_title, a.getName()))
            .setMessage(getString(R.string.delete_appliance_message))
            .setPositiveButton(getString(R.string.delete), (d, w) -> {
                db.deleteAppliance(a.getId());
                Toast.makeText(this, getString(R.string.toast_appliance_deleted),
                    Toast.LENGTH_SHORT).show();
                com.wattwise.ai.notifications.OverloadNotifier.checkAll(this);
                refresh();
            })
            .setNegativeButton(getString(R.string.cancel), null)
            .show();
    }

    private void showRenameDialog() {
        EditText input = new EditText(this);
        input.setText(room.getName());
        input.setSingleLine(true);
        LinearLayout wrapper = new LinearLayout(this);
        wrapper.setPadding(dp(24), dp(8), dp(24), 0);
        wrapper.addView(input, new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        new AlertDialog.Builder(this)
            .setTitle(getString(R.string.rename_room))
            .setView(wrapper)
            .setPositiveButton(getString(R.string.save), (d, w) -> {
                String name = input.getText().toString().trim();
                if (name.isEmpty()) {
                    Toast.makeText(this, getString(R.string.error_name_required),
                        Toast.LENGTH_SHORT).show();
                    return;
                }
                db.updateRoom(roomId, name);
                Toast.makeText(this, getString(R.string.toast_room_renamed),
                    Toast.LENGTH_SHORT).show();
                refresh();
            })
            .setNegativeButton(getString(R.string.cancel), null)
            .show();
    }

    private void confirmDeleteRoom() {
        new AlertDialog.Builder(this)
            .setTitle(getString(R.string.delete_room_title, room.getName()))
            .setMessage(getString(R.string.delete_room_message))
            .setPositiveButton(getString(R.string.delete), (d, w) -> {
                db.deleteRoom(roomId);
                Toast.makeText(this, getString(R.string.toast_room_deleted),
                    Toast.LENGTH_SHORT).show();
                finish();
            })
            .setNegativeButton(getString(R.string.cancel), null)
            .show();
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
