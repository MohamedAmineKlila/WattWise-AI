package com.wattwise.ai;

import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.wattwise.ai.data.BillAnalyzer;
import com.wattwise.ai.data.TariffStore;
import com.wattwise.ai.data.WattWiseDb;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * ELECTRICITY BILL ANALYSIS (AI feature #5).
 *
 * The user enters the kWh printed on their STEG bill; BillAnalyzer
 * compares it with the estimate built from their own appliances and
 * explains the gap in plain language. Every analysis is saved in the
 * SQLite database (history below).
 *
 * HONESTY: this is a software comparison, not a reading of the bill
 * itself and never a diagnosis of the installation. Differences are
 * explained by data entry / usage - nothing here means a fault.
 */
public class BillActivity extends AppCompatActivity {

    private WattWiseDb db;
    private TariffStore tariffStore;

    private EditText inputBilledKwh;
    private EditText inputNote;
    private TextView txtError;
    private TextView txtAnalysis;
    private TextView txtNoHistory;
    private LinearLayout historyContainer;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_bill);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        db = new WattWiseDb(this);
        tariffStore = TariffStore.getInstance(this);

        inputBilledKwh = findViewById(R.id.inputBilledKwh);
        inputNote = findViewById(R.id.inputNote);
        txtError = findViewById(R.id.txtError);
        txtAnalysis = findViewById(R.id.txtAnalysis);
        txtNoHistory = findViewById(R.id.txtNoHistory);
        historyContainer = findViewById(R.id.historyContainer);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        findViewById(R.id.btnAnalyse).setOnClickListener(v -> analyse());

        showHistory();
    }

    /** Validates the input, runs the comparison and saves the analysis. */
    private void analyse() {
        String raw = inputBilledKwh.getText().toString().trim().replace(',', '.');
        if (raw.isEmpty()) {
            showError(getString(R.string.bill_empty));
            return;
        }
        double billedKwh;
        try {
            billedKwh = Double.parseDouble(raw);
        } catch (NumberFormatException e) {
            showError(getString(R.string.bill_empty));
            return;
        }
        if (billedKwh < 0) {
            showError(getString(R.string.error_values_positive));
            return;
        }

        BillAnalyzer.Analysis analysis = BillAnalyzer.analyze(
            billedKwh, db.getAllAppliances(), tariffStore.getConfig());

        txtAnalysis.setText(analysis.summary);
        txtAnalysis.setVisibility(View.VISIBLE);

        db.insertBill(billedKwh, inputNote.getText().toString().trim());
        inputNote.setText("");
        Toast.makeText(this, getString(R.string.bill_saved), Toast.LENGTH_SHORT).show();
        showHistory();
    }

    /** Rebuilds the saved-analyses list as small cards (LAB style). */
    private void showHistory() {
        List<String[]> bills = db.getBills();
        historyContainer.removeAllViews();
        txtNoHistory.setVisibility(bills.isEmpty() ? View.VISIBLE : View.GONE);

        SimpleDateFormat format = new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault());
        for (String[] bill : bills) {
            TextView row = new TextView(this);
            String note = bill[1] == null || bill[1].isEmpty() ? "" : "  -  " + bill[1];
            String when;
            try {
                when = format.format(new Date(Long.parseLong(bill[2])));
            } catch (NumberFormatException e) {
                when = "";
            }
            row.setText(getString(R.string.kwh_value, trimNumber(bill[0]))
                + "  •  " + when + note);
            row.setTextSize(13);
            row.setPadding(0, dp(6), 0, dp(6));
            historyContainer.addView(row);
        }
    }

    /** "250.0" -> "250" for compact display. */
    private String trimNumber(String value) {
        try {
            double d = Double.parseDouble(value);
            if (d == Math.floor(d)) {
                return String.valueOf((long) d);
            }
            return String.format(Locale.US, "%.2f", d);
        } catch (NumberFormatException e) {
            return value;
        }
    }

    private void showError(String message) {
        txtError.setText(message);
        txtError.setVisibility(View.VISIBLE);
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
