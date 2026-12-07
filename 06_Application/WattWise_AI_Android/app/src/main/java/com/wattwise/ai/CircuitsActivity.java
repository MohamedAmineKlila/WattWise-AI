package com.wattwise.ai;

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

import com.wattwise.ai.data.CircuitCalculator;
import com.wattwise.ai.data.WattWiseDb;
import com.wattwise.ai.notifications.OverloadNotifier;
import com.wattwise.ai.data.model.Appliance;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * CIRCUITS & RISK CHECK.
 *
 * The user creates circuits (name, voltage, breaker rating) and assigns
 * appliances to them. For each circuit we estimate the current:
 *
 *     current (A) = total watts of the assigned appliances / voltage
 *
 * and compare it with the breaker rating to show a possible overload.
 *
 * HONESTY (stated on screen too): this is a SOFTWARE ESTIMATE based on
 * the entered values. It is NOT an electrical inspection, it says
 * nothing about the real wiring, and any real problem must be checked
 * by a professional electrician.
 */
public class CircuitsActivity extends AppCompatActivity {

    private WattWiseDb db;
    private TextView txtEmpty;
    private ListView circuitsList;
    private List<WattWiseDb.Circuit> circuits = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_circuits);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        db = new WattWiseDb(this);
        txtEmpty = findViewById(R.id.txtEmpty);
        circuitsList = findViewById(R.id.circuitsList);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        findViewById(R.id.btnAddCircuit).setOnClickListener(v -> showCircuitDialog(null));
    }

    @Override
    protected void onResume() {
        super.onResume();
        refresh();
    }

    /** Reloads the circuits from SQLite and rebuilds the cards. */
    private void refresh() {
        circuits = db.getAllCircuits();
        txtEmpty.setVisibility(circuits.isEmpty() ? View.VISIBLE : View.GONE);
        circuitsList.setAdapter(new ArrayAdapter<String>(this,
            android.R.layout.simple_list_item_1) {
            @Override
            public int getCount() {
                return circuits.size();
            }

            @Override
            public View getView(int position, View convertView, ViewGroup parent) {
                return createCircuitCard(circuits.get(position));
            }
        });
        OverloadNotifier.checkAll(this);
    }

    /** One circuit card: name, current vs breaker, overload warning, actions. */
    private View createCircuitCard(WattWiseDb.Circuit circuit) {
        List<Appliance> assigned = db.getAppliancesOfCircuit(circuit);
        double totalW = CircuitCalculator.totalWatts(assigned);
        double amps = CircuitCalculator.currentAmps(totalW, circuit.getVoltage());
        boolean overloaded = CircuitCalculator.isOverloaded(amps, circuit.getBreakerRatingA());

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackgroundColor(getResources().getColor(R.color.surface_light, getTheme()));
        card.setPadding(dp(16), dp(16), dp(16), dp(16));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        params.setMargins(0, 0, 0, dp(8));
        card.setLayoutParams(params);

        TextView name = new TextView(this);
        name.setText(circuit.getName());
        name.setTextSize(16);
        name.setTypeface(null, android.graphics.Typeface.BOLD);
        name.setTextColor(getResources().getColor(
            overloaded ? R.color.error_light : R.color.primary_light, getTheme()));
        card.addView(name);

        TextView current = new TextView(this);
        current.setText(getString(R.string.circuit_current,
            String.format(Locale.US, "%.1f", amps)));
        current.setTextSize(14);
        card.addView(current);

        TextView breaker = new TextView(this);
        breaker.setText(getString(R.string.circuit_breaker_used,
            String.format(Locale.US, "%.1f", amps),
            String.format(Locale.US, "%.1f", circuit.getBreakerRatingA())));
        breaker.setTextSize(13);
        breaker.setAlpha(0.7f);
        card.addView(breaker);

        TextView assignedLine = new TextView(this);
        assignedLine.setText(getString(R.string.circuit_assign, assigned.size())
            + "  •  " + getString(R.string.kwh_value,
            com.wattwise.ai.data.EnergyCalculator.formatKwh(
                com.wattwise.ai.data.EnergyCalculator.homeMonthlyKwh(assigned))));
        assignedLine.setTextSize(13);
        assignedLine.setAlpha(0.7f);
        card.addView(assignedLine);

        // Verdict - honest wording (estimate, no fault claims).
        TextView verdict = new TextView(this);
        if (overloaded) {
            verdict.setText(getString(R.string.circuit_overload,
                String.format(Locale.US, "%.1f", amps),
                String.format(Locale.US, "%.1f", circuit.getBreakerRatingA())));
            verdict.setTextColor(getResources().getColor(R.color.error_light, getTheme()));
        } else {
            verdict.setText(getString(R.string.circuit_ok,
                String.format(Locale.US, "%.1f", circuit.getBreakerRatingA())));
        }
        verdict.setTextSize(13);
        card.addView(verdict);

        // Actions: edit / assign / delete
        LinearLayout buttons = new LinearLayout(this);
        buttons.setOrientation(LinearLayout.HORIZONTAL);
        buttons.setPadding(0, dp(8), 0, 0);

        Button btnEdit = new Button(this);
        btnEdit.setText(getString(R.string.edit_circuit));
        btnEdit.setAllCaps(false);
        btnEdit.setTextSize(12);
        buttons.addView(btnEdit, new LinearLayout.LayoutParams(
            0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));

        Button btnAssign = new Button(this);
        btnAssign.setText(getString(R.string.assign_appliances));
        btnAssign.setAllCaps(false);
        btnAssign.setTextSize(12);
        buttons.addView(btnAssign, new LinearLayout.LayoutParams(
            0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));

        Button btnDelete = new Button(this);
        btnDelete.setText(getString(R.string.delete));
        btnDelete.setAllCaps(false);
        btnDelete.setTextSize(12);
        btnDelete.setTextColor(getResources().getColor(R.color.error_light, getTheme()));
        buttons.addView(btnDelete, new LinearLayout.LayoutParams(
            0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));

        card.addView(buttons);

        btnEdit.setOnClickListener(v -> showCircuitDialog(circuit));
        btnAssign.setOnClickListener(v -> showAssignDialog(circuit));
        btnDelete.setOnClickListener(v -> confirmDelete(circuit));
        return card;
    }

    /**
     * Add / edit dialog: name, voltage, breaker rating. The appliances
     * are assigned in a second dialog (multi-choice).
     */
    private void showCircuitDialog(WattWiseDb.Circuit existing) {
        LinearLayout form = new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding(dp(24), dp(8), dp(24), 0);

        EditText inputName = new EditText(this);
        inputName.setHint(getString(R.string.circuit_name));
        inputName.setSingleLine(true);
        form.addView(inputName);

        EditText inputVoltage = new EditText(this);
        inputVoltage.setHint(getString(R.string.circuit_voltage));
        inputVoltage.setInputType(android.text.InputType.TYPE_CLASS_NUMBER
            | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);
        form.addView(inputVoltage);

        EditText inputBreaker = new EditText(this);
        inputBreaker.setHint(getString(R.string.circuit_breaker));
        inputBreaker.setInputType(android.text.InputType.TYPE_CLASS_NUMBER
            | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);
        form.addView(inputBreaker);

        if (existing != null) {
            inputName.setText(existing.getName());
            inputVoltage.setText(String.valueOf(existing.getVoltage()));
            inputBreaker.setText(String.valueOf(existing.getBreakerRatingA()));
        } else {
            // Sensible Tunisian household defaults (230 V / 16 A breaker).
            inputVoltage.setText("230");
            inputBreaker.setText("16");
        }

        new AlertDialog.Builder(this)
            .setTitle(existing == null ? getString(R.string.add_circuit)
                : getString(R.string.edit_circuit))
            .setView(form)
            .setPositiveButton(getString(R.string.save), (d, w) -> {
                String name = inputName.getText().toString().trim();
                double voltage = parse(inputVoltage, 0);
                double breaker = parse(inputBreaker, 0);
                if (name.isEmpty()) {
                    Toast.makeText(this, getString(R.string.error_name_required),
                        Toast.LENGTH_SHORT).show();
                    return;
                }
                if (voltage <= 0 || breaker <= 0) {
                    Toast.makeText(this, getString(R.string.error_values_positive),
                        Toast.LENGTH_SHORT).show();
                    return;
                }
                WattWiseDb.Circuit circuit = existing != null
                    ? existing : new WattWiseDb.Circuit();
                circuit.setName(name);
                circuit.setVoltage(voltage);
                circuit.setBreakerRatingA(breaker);
                if (circuit.getApplianceIds() == null) circuit.setApplianceIds("");

                if (existing != null) {
                    db.updateCircuit(circuit);
                } else {
                    db.insertCircuit(circuit);
                }
                Toast.makeText(this, getString(R.string.toast_circuit_saved),
                    Toast.LENGTH_SHORT).show();
                refresh();
            })
            .setNegativeButton(getString(R.string.cancel), null)
            .show();
    }

    /** Multi-choice dialog to assign / unassign appliances on a circuit. */
    private void showAssignDialog(WattWiseDb.Circuit circuit) {
        List<Appliance> all = db.getAllAppliances();
        if (all.isEmpty()) {
            Toast.makeText(this, getString(R.string.no_appliances_for_circuit),
                Toast.LENGTH_SHORT).show();
            return;
        }

        String[] names = new String[all.size()];
        boolean[] checked = new boolean[all.size()];
        for (int i = 0; i < all.size(); i++) {
            names[i] = all.get(i).getName();
            String ids = circuit.getApplianceIds() == null ? "" : circuit.getApplianceIds();
            for (String idStr : ids.split(",")) {
                if (idStr.trim().equals(String.valueOf(all.get(i).getId()))) {
                    checked[i] = true;
                }
            }
        }

        new AlertDialog.Builder(this)
            .setTitle(getString(R.string.assign_appliances))
            .setMultiChoiceItems(names, checked,
                (dialog, which, isChecked) -> checked[which] = isChecked)
            .setPositiveButton(getString(R.string.save), (dialog, w) -> {
                StringBuilder sb = new StringBuilder();
                for (int i = 0; i < all.size(); i++) {
                    if (checked[i]) {
                        if (sb.length() > 0) sb.append(",");
                        sb.append(all.get(i).getId());
                    }
                }
                circuit.setApplianceIds(sb.toString());
                db.updateCircuit(circuit);
                Toast.makeText(this, getString(R.string.toast_circuit_saved),
                    Toast.LENGTH_SHORT).show();
                refresh();
            })
            .setNegativeButton(getString(R.string.cancel), null)
            .show();
    }

    private void confirmDelete(WattWiseDb.Circuit circuit) {
        new AlertDialog.Builder(this)
            .setTitle(getString(R.string.delete_circuit_title, circuit.getName()))
            .setMessage(getString(R.string.delete_circuit_message))
            .setPositiveButton(getString(R.string.delete), (d, w) -> {
                db.deleteCircuit(circuit.getId());
                Toast.makeText(this, getString(R.string.toast_circuit_deleted),
                    Toast.LENGTH_SHORT).show();
                refresh();
            })
            .setNegativeButton(getString(R.string.cancel), null)
            .show();
    }

    private double parse(EditText field, double fallback) {
        String raw = field.getText().toString().trim().replace(',', '.');
        if (raw.isEmpty()) return fallback;
        try {
            return Double.parseDouble(raw);
        } catch (NumberFormatException e) {
            return fallback;
        }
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
