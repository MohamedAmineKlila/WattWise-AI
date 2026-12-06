package com.wattwise.ai;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.wattwise.ai.data.BillCalculator;
import com.wattwise.ai.data.EnergyCalculator;
import com.wattwise.ai.data.TariffConfig;
import com.wattwise.ai.data.TariffStore;
import com.wattwise.ai.data.TariffTranche;
import com.wattwise.ai.data.WattWiseDb;

import java.util.ArrayList;
import java.util.List;

/**
 * STEG ESTIMATOR:
 *  1. monthly consumption (entered, or taken from the app total)
 *  2. tariff configuration (HONESTY: starts at 0.0 = "not configured";
 *     we never ship official STEG prices)
 *  3. estimated bill with the per-tranche breakdown.
 */
public class EstimatorActivity extends AppCompatActivity {

    private TariffStore tariffStore;
    private WattWiseDb db;

    private EditText inputConsumption;
    private CheckBox checkUseTotal;
    private EditText inputFee;
    private EditText inputLimit1;
    private EditText inputRate1;
    private EditText inputRate2;
    private TextView txtTariffWarning;
    private TextView txtBillResult;
    private TextView txtBreakdown;
    private TextView txtError;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_estimator);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        tariffStore = TariffStore.getInstance(this);
        db = new WattWiseDb(this);

        inputConsumption = findViewById(R.id.inputConsumption);
        checkUseTotal = findViewById(R.id.checkUseTotal);
        inputFee = findViewById(R.id.inputFee);
        inputLimit1 = findViewById(R.id.inputLimit1);
        inputRate1 = findViewById(R.id.inputRate1);
        inputRate2 = findViewById(R.id.inputRate2);
        txtTariffWarning = findViewById(R.id.txtTariffWarning);
        txtBillResult = findViewById(R.id.txtBillResult);
        txtBreakdown = findViewById(R.id.txtBreakdown);
        txtError = findViewById(R.id.txtError);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        findViewById(R.id.btnSaveRates).setOnClickListener(v -> saveRates());
        findViewById(R.id.btnResetRates).setOnClickListener(v -> resetRates());
        checkUseTotal.setOnCheckedChangeListener((b, checked) -> {
            if (checked) {
                double total = EnergyCalculator.homeMonthlyKwh(db.getAllAppliances());
                inputConsumption.setText(EnergyCalculator.formatKwh(total));
            }
        });

        fillTariffFields();
        computeBill();
        refreshUseTotalLabel();
    }

    /** Labels the "use dashboard total" checkbox with the real total. */
    private void refreshUseTotalLabel() {
        double total = EnergyCalculator.homeMonthlyKwh(db.getAllAppliances());
        checkUseTotal.setText(getString(R.string.use_dashboard_total,
            EnergyCalculator.formatKwh(total)));
    }

    /** Shows the saved tariff in the fields (empty = unconfigured). */
    private void fillTariffFields() {
        TariffConfig tariff = tariffStore.getConfig();
        inputFee.setText(tariff.getSubscriptionFeeTnd() == 0.0
            ? "" : String.valueOf(tariff.getSubscriptionFeeTnd()));

        List<TariffTranche> tranches = tariff.getTranches();
        if (tranches.size() == 1) {
            // Flat: one unlimited tranche -> only the "rate above" box.
            inputRate2.setText(tranches.get(0).getRateTndPerKwh() == 0.0
                ? "" : String.valueOf(tranches.get(0).getRateTndPerKwh()));
        } else if (tranches.size() >= 2) {
            TariffTranche first = tranches.get(0);
            inputLimit1.setText(first.getLimitKwh() == Double.POSITIVE_INFINITY
                ? "" : String.valueOf(first.getLimitKwh()));
            inputRate1.setText(String.valueOf(first.getRateTndPerKwh()));
            TariffTranche last = tranches.get(tranches.size() - 1);
            inputRate2.setText(String.valueOf(last.getRateTndPerKwh()));
        }
    }

    /** Validates the tariff fields and saves them (Toast on success). */
    private void saveRates() {
        double fee = parse(inputFee, 0);
        Double limit1 = parseOptional(inputLimit1);
        double rate1 = parse(inputRate1, 0);
        double rate2 = parse(inputRate2, 0);

        if (fee < 0 || rate1 < 0 || rate2 < 0 || (limit1 != null && limit1 < 0)) {
            showError(getString(R.string.error_values_positive));
            return;
        }
        List<TariffTranche> tranches = new ArrayList<>();
        if (limit1 == null) {
            // Flat tariff: everything at the "rate above" value.
            tranches.add(new TariffTranche(Double.POSITIVE_INFINITY, rate2));
        } else {
            tranches.add(new TariffTranche(limit1, rate1));
            tranches.add(new TariffTranche(Double.POSITIVE_INFINITY, rate2));
        }
        tariffStore.save(new TariffConfig(fee, tranches));
        Toast.makeText(this, getString(R.string.toast_rates_saved), Toast.LENGTH_SHORT).show();
        fillTariffFields();
        computeBill();
    }

    /** Restores the default (unconfigured) tariff - never invents prices. */
    private void resetRates() {
        tariffStore.reset();
        inputFee.setText("");
        inputLimit1.setText("");
        inputRate1.setText("");
        inputRate2.setText("");
        Toast.makeText(this, getString(R.string.reset), Toast.LENGTH_SHORT).show();
        computeBill();
    }

    /** Step 3: estimated bill + per-tranche breakdown. */
    private void computeBill() {
        TariffConfig tariff = tariffStore.getConfig();
        txtTariffWarning.setVisibility(tariff.isConfigured() ? View.GONE : View.VISIBLE);

        double kwh = parse(inputConsumption, 0);
        double bill = BillCalculator.estimateBillTnd(kwh, tariff);

        if (!tariff.isConfigured()) {
            txtBillResult.setText(getString(R.string.result_zero_note));
            txtBreakdown.setText("");
            return;
        }
        txtBillResult.setText(BillCalculator.formatTnd(bill) + " "
            + getString(R.string.unit_tnd) + " / " + getString(R.string.per_month));
        StringBuilder sb = new StringBuilder();
        sb.append(getString(R.string.subscription_fee_line,
            BillCalculator.formatTnd(tariff.getSubscriptionFeeTnd()))).append("\n");
        for (String line : BillCalculator.breakdown(kwh, tariff)) {
            sb.append(line).append("\n");
        }
        txtBreakdown.setText(sb.toString().trim());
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

    private Double parseOptional(EditText field) {
        String raw = field.getText().toString().trim().replace(',', '.');
        if (raw.isEmpty()) return null;
        try {
            return Double.parseDouble(raw);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private void showError(String message) {
        txtError.setText(message);
        txtError.setVisibility(View.VISIBLE);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (db != null) db.close();
    }
}
