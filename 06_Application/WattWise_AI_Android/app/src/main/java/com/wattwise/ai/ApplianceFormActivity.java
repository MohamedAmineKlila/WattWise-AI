package com.wattwise.ai;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.wattwise.ai.data.ApplianceCatalog;
import com.wattwise.ai.data.WattWiseDb;
import com.wattwise.ai.data.model.Appliance;
import com.wattwise.ai.data.model.UsageSession;
import com.wattwise.ai.notifications.OverloadNotifier;
import com.wattwise.ai.work.UsageSessionExpiryWorker;

import androidx.work.Data;
import androidx.work.ExistingWorkPolicy;
import androidx.work.OneTimeWorkRequest;
import androidx.work.WorkManager;

import java.util.concurrent.TimeUnit;

import java.util.List;

/**
 * APPLIANCE FORM - the review / confirm step shared by the three
 * registration paths:
 *   1. MANUAL: fill the fields yourself
 *   2. LABEL SCAN: ScannerActivity prefills the fields (intent extras)
 *   3. SEARCH: the built-in catalogue prefills the fields
 * Nothing is saved before the user presses Save (OCR is never trusted
 * blindly - always review first).
 */
public class ApplianceFormActivity extends AppCompatActivity {

    private WattWiseDb db;
    private long roomId = -1;
    private long applianceId = -1; // -1 = add mode
    private Appliance existing;

    private EditText inputName;
    private EditText inputBrand;
    private EditText inputModel;
    private Spinner spinnerCategory;
    private EditText inputPower;
    private EditText inputVoltage;
    private EditText inputCurrent;
    private EditText inputFrequency;
    private EditText inputPurchaseDate;
    private Spinner spinnerCondition;
    private EditText inputHours;
    private EditText inputDays;
    private CheckBox checkLabel;
    private EditText inputLabelKwh;
    private TextView txtError;
    private EditText inputSearch;
    private ListView searchResults;
    private TextView txtSessionStatus;
    private Spinner spinnerDuration;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_appliance_form);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        db = new WattWiseDb(this);
        roomId = getIntent().getLongExtra("roomId", -1);
        applianceId = getIntent().getLongExtra("applianceId", -1);

        bindViews();
        setupSpinners();
        setupSearch();
        setupDurationSpinner();
        setupSessionButtons();

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        findViewById(R.id.btnSave).setOnClickListener(v -> save());
        checkLabel.setOnCheckedChangeListener((b, checked) ->
            inputLabelKwh.setVisibility(checked ? View.VISIBLE : View.GONE));

        findViewById(R.id.btnMaintenance).setOnClickListener(v -> {
            if (applianceId == -1) {
                Toast.makeText(this, "Save the appliance first", Toast.LENGTH_SHORT).show();
                return;
            }
            Intent i = new Intent(this, MaintenanceActivity.class);
            startActivity(i);
        });

        if (applianceId != -1) {
            loadExisting();
        } else {
            // Prefill from the scanner (path 2: label scan -> review).
            applyScanExtras();
        }
        refreshSessionStatus();
    }

    private void bindViews() {
        inputName = findViewById(R.id.inputName);
        inputBrand = findViewById(R.id.inputBrand);
        inputModel = findViewById(R.id.inputModel);
        spinnerCategory = findViewById(R.id.spinnerCategory);
        inputPower = findViewById(R.id.inputPower);
        inputVoltage = findViewById(R.id.inputVoltage);
        inputCurrent = findViewById(R.id.inputCurrent);
        inputFrequency = findViewById(R.id.inputFrequency);
        inputPurchaseDate = findViewById(R.id.inputPurchaseDate);
        spinnerCondition = findViewById(R.id.spinnerCondition);
        inputHours = findViewById(R.id.inputHours);
        inputDays = findViewById(R.id.inputDays);
        checkLabel = findViewById(R.id.checkLabel);
        inputLabelKwh = findViewById(R.id.inputLabelKwh);
        txtError = findViewById(R.id.txtError);
        inputSearch = findViewById(R.id.inputSearch);
        searchResults = findViewById(R.id.searchResults);
        txtSessionStatus = findViewById(R.id.txtSessionStatus);
        spinnerDuration = findViewById(R.id.spinnerDuration);

        TextView txtTitle = findViewById(R.id.txtTitle);
        txtTitle.setText(applianceId != -1
            ? getString(R.string.edit_appliance)
            : getString(R.string.add_appliance));
    }

    private void setupSpinners() {
        ArrayAdapter<CharSequence> categories = ArrayAdapter.createFromResource(
            this, R.array.appliance_categories, android.R.layout.simple_spinner_dropdown_item);
        spinnerCategory.setAdapter(categories);

        ArrayAdapter<CharSequence> conditions = ArrayAdapter.createFromResource(
            this, R.array.appliance_conditions, android.R.layout.simple_spinner_dropdown_item);
        spinnerCondition.setAdapter(conditions);
    }

    /** Path 3: search a common appliance to prefill the form. */
    private void setupSearch() {
        findViewById(R.id.btnSearch).setOnClickListener(v -> runSearch());
        inputSearch.setOnEditorActionListener((tv, actionId, event) -> {
            runSearch();
            return true;
        });
    }

    private void runSearch() {
        List<ApplianceCatalog.Entry> results = ApplianceCatalog.search(
            inputSearch.getText().toString());
        if (results.isEmpty()) {
            Toast.makeText(this, getString(R.string.search_no_results),
                Toast.LENGTH_SHORT).show();
            searchResults.setVisibility(View.GONE);
            return;
        }
        String[] names = new String[results.size()];
        for (int i = 0; i < results.size(); i++) {
            names[i] = results.get(i).name + "  (" + results.get(i).category + ")";
        }
        searchResults.setAdapter(new ArrayAdapter<>(this,
            android.R.layout.simple_list_item_1, names));
        searchResults.setVisibility(View.VISIBLE);
        searchResults.setOnItemClickListener((AdapterView<?> parent, View view,
                                               int position, long id) -> {
            fillFromEntry(results.get(position));
            searchResults.setVisibility(View.GONE);
            inputSearch.setText("");
        });
    }

    /** Prefills the form from a catalogue entry (user reviews before save). */
    private void fillFromEntry(ApplianceCatalog.Entry entry) {
        inputName.setText(entry.name);
        inputPower.setText(String.valueOf(entry.powerWatts));
        inputHours.setText(String.valueOf(entry.hoursPerDay));
        inputDays.setText("30");
        selectCategory(entry.category);
        Toast.makeText(this, getString(R.string.ocr_found, entry.name),
            Toast.LENGTH_SHORT).show();
    }

    private void selectCategory(String category) {
        ArrayAdapter<CharSequence> adapter = (ArrayAdapter<CharSequence>) spinnerCategory.getAdapter();
        for (int i = 0; i < adapter.getCount(); i++) {
            if (adapter.getItem(i).toString().equalsIgnoreCase(category)) {
                spinnerCategory.setSelection(i);
                return;
            }
        }
    }

    /** Loads the appliance when editing (path 1 continues here too). */
    private void loadExisting() {
        for (Appliance a : db.getAllAppliances()) {
            if (a.getId() == applianceId) {
                existing = a;
            }
        }
        if (existing == null) {
            finish();
            return;
        }
        roomId = existing.getRoomId();
        inputName.setText(existing.getName());
        inputBrand.setText(existing.getBrand());
        inputModel.setText(existing.getModel());
        selectCategory(existing.getCategory());
        inputPower.setText(String.valueOf(existing.getPowerWatts()));
        if (existing.getVoltage() > 0) inputVoltage.setText(String.valueOf(existing.getVoltage()));
        if (existing.getCurrent() > 0) inputCurrent.setText(String.valueOf(existing.getCurrent()));
        if (existing.getFrequency() > 0) inputFrequency.setText(String.valueOf(existing.getFrequency()));
        inputPurchaseDate.setText(existing.getPurchaseDate());
        selectCondition(existing.getCondition());
        inputHours.setText(String.valueOf(existing.getHoursPerDay()));
        inputDays.setText(String.valueOf(existing.getDaysPerMonth()));
        checkLabel.setChecked(existing.isUseLabelConsumption());
        inputLabelKwh.setVisibility(existing.isUseLabelConsumption() ? View.VISIBLE : View.GONE);
        inputLabelKwh.setText(String.valueOf(existing.getLabelKwhPerDay()));
    }

    private void selectCondition(String condition) {
        if (condition == null || condition.isEmpty()) return;
        ArrayAdapter<CharSequence> adapter = (ArrayAdapter<CharSequence>) spinnerCondition.getAdapter();
        for (int i = 0; i < adapter.getCount(); i++) {
            if (adapter.getItem(i).toString().equalsIgnoreCase(condition)) {
                spinnerCondition.setSelection(i);
                return;
            }
        }
    }

    /** Prefills from ScannerActivity extras (OCR suggestions only). */
    private void applyScanExtras() {
        String scanName = getIntent().getStringExtra("scanName");
        double scanPower = getIntent().getDoubleExtra("scanPower", -1);
        double scanKwh = getIntent().getDoubleExtra("scanKwh", -1);
        long scanRoomId = getIntent().getLongExtra("roomId", -1);
        if (scanRoomId != -1) {
            roomId = scanRoomId;
        }
        if (scanName != null && !scanName.isEmpty()) {
            inputName.setText(scanName);
        }
        if (scanPower > 0) {
            inputPower.setText(String.valueOf(scanPower));
        }
        if (scanKwh > 0) {
            checkLabel.setChecked(true);
            inputLabelKwh.setVisibility(View.VISIBLE);
            inputLabelKwh.setText(String.valueOf(scanKwh));
        }
        if (getIntent().getBooleanExtra("fromScan", false)) {
            Toast.makeText(this, getString(R.string.review_title), Toast.LENGTH_SHORT).show();
        }
    }

    private void setupDurationSpinner() {
        String[] opts = {"30 min", "1 hour", "2 hours", "3 hours", "4 hours"};
        int[] mins = {30, 60, 120, 180, 240};
        ArrayAdapter<String> ad = new ArrayAdapter<>(this,
            android.R.layout.simple_spinner_dropdown_item, opts);
        spinnerDuration.setAdapter(ad);
        spinnerDuration.setTag(mins);
    }

    private void setupSessionButtons() {
        findViewById(R.id.btnStartSession).setOnClickListener(v -> startSession());
        findViewById(R.id.btnStopSession).setOnClickListener(v -> stopSession());
        refreshSessionStatus();
    }

    private void refreshSessionStatus() {
        if (applianceId == -1) {
            txtSessionStatus.setText("Save the appliance first to track usage.");
            return;
        }
        UsageSession s = db.getActiveSession(applianceId);
        if (s == null) {
            txtSessionStatus.setText("No active session.");
        } else {
            long mins = (System.currentTimeMillis() - s.getStartedAt()) / 60000;
            txtSessionStatus.setText("Active since " + mins + " min"
                + (s.getExpectedMinutes() > 0 ? " (reminder at " + s.getExpectedMinutes() + " min)" : ""));
        }
    }

    private void startSession() {
        if (applianceId == -1) {
            Toast.makeText(this, "Save the appliance first", Toast.LENGTH_SHORT).show();
            return;
        }
        int[] mins = (int[]) spinnerDuration.getTag();
        int expected = mins[spinnerDuration.getSelectedItemPosition()];
        db.startSession(applianceId, expected);
        // schedule expiry notification
        UsageSession s = db.getActiveSession(applianceId);
        if (s != null && expected > 0) {
            Data data = new Data.Builder().putLong(UsageSessionExpiryWorker.KEY_SESSION_ID, s.getId()).build();
            OneTimeWorkRequest req = new OneTimeWorkRequest.Builder(UsageSessionExpiryWorker.class)
                .setInitialDelay(expected, TimeUnit.MINUTES)
                .setInputData(data).build();
            WorkManager.getInstance(this).enqueueUniqueWork(
                "usage_expiry_" + s.getId(), ExistingWorkPolicy.REPLACE, req);
        }
        Toast.makeText(this, "Session started", Toast.LENGTH_SHORT).show();
        refreshSessionStatus();
    }

    private void stopSession() {
        if (applianceId == -1) return;
        UsageSession s = db.getActiveSession(applianceId);
        if (s == null) {
            Toast.makeText(this, "No active session", Toast.LENGTH_SHORT).show();
            return;
        }
        db.endSession(s.getId());
        WorkManager.getInstance(this).cancelUniqueWork("usage_expiry_" + s.getId());
        // estimate energy from duration
        long mins = (System.currentTimeMillis() - s.getStartedAt()) / 60000;
        Appliance a = db.getApplianceById(applianceId);
        if (a != null) {
            double hours = mins / 60.0;
            double kwh = (a.getPowerWatts() * hours) / 1000.0;
            Toast.makeText(this, String.format(java.util.Locale.US,
                "Session stopped: %.2f kWh estimated", kwh), Toast.LENGTH_LONG).show();
        } else {
            Toast.makeText(this, "Session stopped", Toast.LENGTH_SHORT).show();
        }
        refreshSessionStatus();
    }

    /** Validates and saves (insert or update) - Toast confirms success. */
    private void save() {
        String name = inputName.getText().toString().trim();
        if (name.isEmpty()) {
            showError(getString(R.string.field_appliance_name) + ": "
                + getString(R.string.error_name_required));
            return;
        }
        boolean useLabel = checkLabel.isChecked();
        double power = parseDouble(inputPower, 0);
        double hours = parseDouble(inputHours, 0);
        double labelKwh = parseDouble(inputLabelKwh, 0);

        if (!useLabel) {
            if (power <= 0) {
                showError(getString(R.string.error_power_invalid));
                return;
            }
            if (hours < 1 || hours > 24) {
                showError(getString(R.string.error_hours_range));
                return;
            }
        } else {
            if (labelKwh <= 0) {
                showError(getString(R.string.error_label_invalid));
                return;
            }
        }
        if (roomId == -1) {
            showError(getString(R.string.no_rooms_error));
            return;
        }

        Appliance a = (existing != null) ? existing : new Appliance();
        a.setRoomId(roomId);
        a.setName(name);
        a.setBrand(inputBrand.getText().toString().trim());
        a.setModel(inputModel.getText().toString().trim());
        a.setCategory(String.valueOf(spinnerCategory.getSelectedItem()));
        a.setPowerWatts(power);
        a.setVoltage(parseDouble(inputVoltage, 0));
        a.setCurrent(parseDouble(inputCurrent, 0));
        a.setFrequency(parseDouble(inputFrequency, 0));
        a.setPurchaseDate(inputPurchaseDate.getText().toString().trim());
        a.setCondition(String.valueOf(spinnerCondition.getSelectedItem()));
        a.setHoursPerDay(hours);
        a.setDaysPerMonth(parseDouble(inputDays, 30));
        a.setUseLabelConsumption(useLabel);
        a.setLabelKwhPerDay(labelKwh);

        if (existing != null) {
            db.updateAppliance(a);
        } else {
            long newId = db.insertAppliance(a);
            if (newId > 0) {
                applianceId = newId;
                a.setId(newId);
                existing = a;
            }
        }

        String roomName = "";
        for (com.wattwise.ai.data.model.HomeRoom r : db.getAllRooms()) {
            if (r.getId() == roomId) {
                roomName = r.getName();
            }
        }
        Toast.makeText(this, getString(R.string.saved_appliance, name, roomName),
            Toast.LENGTH_SHORT).show();
        OverloadNotifier.checkAll(this);
        finish();
    }

    private double parseDouble(EditText field, double fallback) {
        String raw = field.getText().toString().trim().replace(',', '.');
        if (raw.isEmpty()) return fallback;
        try {
            return Double.parseDouble(raw);
        } catch (NumberFormatException e) {
            return fallback;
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
