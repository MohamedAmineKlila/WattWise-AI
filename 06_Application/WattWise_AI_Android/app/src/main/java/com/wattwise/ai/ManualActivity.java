package com.wattwise.ai;

import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.wattwise.ai.data.BillCalculator;
import com.wattwise.ai.data.EnergyCalculator;
import com.wattwise.ai.data.TariffStore;
import com.wattwise.ai.data.WattWiseDb;
import com.wattwise.ai.data.model.Appliance;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * UNDERSTAND MY APPLIANCE (AI feature #4): pick an appliance and get a
 * plain-language explanation of its numbers (power, hours, monthly kWh,
 * estimated cost) computed from the real database values.
 *
 * HONESTY: every figure shown comes from the user's own data; costs are
 * marked as estimates and show "not configured" when no STEG rates are
 * entered. No specifications are invented.
 */
public class ManualActivity extends AppCompatActivity {

    private WattWiseDb db;
    private Spinner spinnerAppliance;
    private TextView txtExplanation;
    private final List<Appliance> appliances = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_manual);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        db = new WattWiseDb(this);
        spinnerAppliance = findViewById(R.id.spinnerAppliance);
        txtExplanation = findViewById(R.id.txtExplanation);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        appliances.addAll(db.getAllAppliances());
        String[] names = new String[appliances.size()];
        for (int i = 0; i < appliances.size(); i++) {
            names[i] = appliances.get(i).getName();
        }
        spinnerAppliance.setAdapter(new ArrayAdapter<>(this,
            android.R.layout.simple_spinner_dropdown_item, names));

        if (appliances.isEmpty()) {
            txtExplanation.setText(getString(R.string.manual_no_selection));
        } else {
            showExplanation(0);
        }

        spinnerAppliance.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                showExplanation(position);
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
    }

    /** Builds the explanation text for the selected appliance. */
    private void showExplanation(int position) {
        if (position < 0 || position >= appliances.size()) {
            txtExplanation.setText(getString(R.string.manual_no_selection));
            return;
        }
        Appliance a = appliances.get(position);
        TariffStore tariffStore = TariffStore.getInstance(this);
        double kwh = EnergyCalculator.monthlyKwh(a);

        StringBuilder sb = new StringBuilder();
        sb.append(a.getName()).append("\n");
        if (!a.getBrand().isEmpty() || !a.getModel().isEmpty()) {
            sb.append(a.getBrand()).append(" ").append(a.getModel()).append("\n");
        }
        sb.append("\n").append(getString(R.string.manual_explanation_title)).append("\n");

        if (EnergyCalculator.useLabelMode(a)) {
            sb.append(getString(R.string.label_consumption_hint)).append("\n");
            sb.append(getString(R.string.appliance_label_mode,
                String.valueOf(a.getLabelKwhPerDay()))).append("\n");
        } else {
            sb.append(getString(R.string.manual_power_line,
                String.valueOf(a.getPowerWatts()))).append("\n");
            sb.append(getString(R.string.manual_usage_line,
                String.valueOf(a.getHoursPerDay()),
                String.valueOf(a.getDaysPerMonth()))).append("\n");
        }
        sb.append("\n").append(getString(R.string.manual_monthly_line,
            EnergyCalculator.formatKwh(kwh))).append("\n");

        if (tariffStore.getConfig().isConfigured()) {
            double cost = BillCalculator.estimateBillTnd(kwh, tariffStore.getConfig());
            sb.append(getString(R.string.manual_cost_line,
                BillCalculator.formatTnd(cost))).append("\n");
        } else {
            sb.append(getString(R.string.manual_no_tariff)).append("\n");
        }

        sb.append("\n").append(String.format(Locale.US, "• %s kWh/month = %.1f kWh/day",
            EnergyCalculator.formatKwh(kwh), kwh / 30.0));
        txtExplanation.setText(sb.toString());
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (db != null) db.close();
    }
}
