package com.wattwise.ai;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.wattwise.ai.data.WattWiseDb;
import com.wattwise.ai.data.model.Appliance;
import com.wattwise.ai.data.model.MaintenanceReminder;
import com.wattwise.ai.work.MaintenanceDueWorker;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

/**
 * MAINTENANCE REMINDERS: list, add, edit, complete, delete.
 */
public class MaintenanceActivity extends AppCompatActivity {

    private WattWiseDb db;
    private ListView list;
    private TextView txtEmpty;
    private List<MaintenanceReminder> reminders = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_maintenance);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        db = new WattWiseDb(this);
        list = findViewById(R.id.maintList);
        txtEmpty = findViewById(R.id.txtEmpty);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        findViewById(R.id.btnAdd).setOnClickListener(v -> showEditDialog(null));

        list.setOnItemClickListener((parent, view, position, id) -> {
            MaintenanceReminder r = reminders.get(position);
            showActionDialog(r);
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        refresh();
    }

    private void refresh() {
        reminders = db.getAllMaintenance();
        txtEmpty.setVisibility(reminders.isEmpty() ? View.VISIBLE : View.GONE);
        list.setAdapter(new ArrayAdapter<String>(this, android.R.layout.simple_list_item_1) {
            @Override public int getCount() { return reminders.size(); }
            @Override public View getView(int position, View convertView, ViewGroup parent) {
                MaintenanceReminder r = reminders.get(position);
                Appliance a = db.getApplianceById(r.getApplianceId());
                String name = (a != null) ? a.getName() : "?";
                TextView tv = new TextView(MaintenanceActivity.this);
                tv.setPadding(16, 16, 16, 16);
                tv.setText((r.isCompleted() ? "[done] " : "") + name + " - " + r.getTask()
                    + "\nDue: " + formatDate(r.getDueDate())
                    + (r.getRepeatDays() > 0 ? "  (every " + r.getRepeatDays() + " days)" : ""));
                tv.setTextSize(14);
                return tv;
            }
        });
    }

    private void showActionDialog(MaintenanceReminder r) {
        String[] opts = r.isCompleted()
            ? new String[]{"Delete"}
            : new String[]{"Mark complete", "Reschedule", "Delete"};
        new AlertDialog.Builder(this)
            .setTitle(r.getTask())
            .setItems(opts, (d, which) -> {
                if (r.isCompleted()) {
                    if (which == 0) delete(r);
                } else {
                    if (which == 0) complete(r);
                    else if (which == 1) reschedule(r);
                    else delete(r);
                }
            })
            .setNegativeButton("Close", null)
            .show();
    }

    private void complete(MaintenanceReminder r) {
        r.setCompleted(true);
        r.setCompletedAt(System.currentTimeMillis());
        db.updateMaintenance(r);
        MaintenanceDueWorker.cancel(this, r.getId());
        Toast.makeText(this, "Marked complete", Toast.LENGTH_SHORT).show();
        refresh();
    }

    private void delete(MaintenanceReminder r) {
        db.deleteMaintenance(r.getId());
        MaintenanceDueWorker.cancel(this, r.getId());
        Toast.makeText(this, "Deleted", Toast.LENGTH_SHORT).show();
        refresh();
    }

    private void reschedule(MaintenanceReminder r) {
        pickDate(r.getDueDate(), date -> {
            r.setDueDate(date);
            r.setCompleted(false);
            r.setCompletedAt(0);
            db.updateMaintenance(r);
            MaintenanceDueWorker.schedule(this, r.getId(), r.getDueDate());
            Toast.makeText(this, "Rescheduled", Toast.LENGTH_SHORT).show();
            refresh();
        });
    }

    private void showEditDialog(MaintenanceReminder existing) {
        List<Appliance> apps = db.getAllAppliances();
        if (apps.isEmpty()) {
            Toast.makeText(this, "Add appliances first", Toast.LENGTH_SHORT).show();
            return;
        }
        String[] names = new String[apps.size()];
        for (int i = 0; i < apps.size(); i++) names[i] = apps.get(i).getName();

        LinearLayout form = new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding(dp(24), dp(8), dp(24), 0);

        Spinner spApp = new Spinner(this);
        spApp.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, names));
        form.addView(spApp);

        EditText inputTask = new EditText(this);
        inputTask.setHint("Task (e.g. Filter cleaning)");
        form.addView(inputTask);

        EditText inputDesc = new EditText(this);
        inputDesc.setHint("Description (optional)");
        form.addView(inputDesc);

        Button btnDate = new Button(this);
        final long[] due = { existing != null ? existing.getDueDate() : startOfDay(System.currentTimeMillis() + 24*60*60*1000L) };
        btnDate.setText("Due: " + formatDate(due[0]));
        btnDate.setOnClickListener(v -> pickDate(due[0], d -> {
            due[0] = d; btnDate.setText("Due: " + formatDate(d));
        }));
        form.addView(btnDate);

        EditText inputRepeat = new EditText(this);
        inputRepeat.setHint("Repeat every N days (0 = one-time)");
        inputRepeat.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        form.addView(inputRepeat);

        if (existing != null) {
            for (int i = 0; i < apps.size(); i++) {
                if (apps.get(i).getId() == existing.getApplianceId()) { spApp.setSelection(i); break; }
            }
            inputTask.setText(existing.getTask());
            inputDesc.setText(existing.getDescription());
            inputRepeat.setText(String.valueOf(existing.getRepeatDays()));
        }

        new AlertDialog.Builder(this)
            .setTitle(existing == null ? "Add maintenance reminder" : "Edit reminder")
            .setView(form)
            .setPositiveButton("Save", (d, w) -> {
                String task = inputTask.getText().toString().trim();
                if (task.isEmpty()) {
                    Toast.makeText(this, "Task required", Toast.LENGTH_SHORT).show();
                    return;
                }
                int repeat = 0;
                try { repeat = Integer.parseInt(inputRepeat.getText().toString().trim()); } catch (Exception ignored) {}
                if (repeat < 0) repeat = 0;

                MaintenanceReminder r = existing != null ? existing : new MaintenanceReminder();
                r.setApplianceId(apps.get(spApp.getSelectedItemPosition()).getId());
                r.setTask(task);
                r.setDescription(inputDesc.getText().toString().trim());
                r.setDueDate(due[0]);
                r.setRepeatDays(repeat);
                r.setCompleted(false);
                r.setCompletedAt(0);
                if (existing == null) r.setCreatedAt(System.currentTimeMillis());

                if (existing != null) db.updateMaintenance(r);
                else { r.setId(db.insertMaintenance(r)); }
                MaintenanceDueWorker.schedule(this, r.getId(), r.getDueDate());
                Toast.makeText(this, "Saved", Toast.LENGTH_SHORT).show();
                refresh();
            })
            .setNegativeButton("Cancel", null)
            .show();
    }

    private void pickDate(long initial, DateCallback cb) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(initial);
        new DatePickerDialog(this, (v, y, m, day) -> {
            Calendar cc = Calendar.getInstance();
            cc.set(y, m, day, 0, 0, 0);
            cc.set(Calendar.MILLISECOND, 0);
            cb.onDate(cc.getTimeInMillis());
        }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).show();
    }

    private long startOfDay(long ms) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(ms);
        c.set(Calendar.HOUR_OF_DAY, 0);
        c.set(Calendar.MINUTE, 0);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        return c.getTimeInMillis();
    }

    private String formatDate(long ms) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(ms);
        return c.get(Calendar.DAY_OF_MONTH) + "/" + (c.get(Calendar.MONTH) + 1) + "/" + c.get(Calendar.YEAR);
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (db != null) db.close();
    }

    interface DateCallback { void onDate(long ms); }
}