package com.wattwise.ai;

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

import com.wattwise.ai.authentication.AuthStore;

import java.util.ArrayList;
import java.util.List;

/**
 * ADMINISTRATION (admin role only - the home screen shows the button
 * only to accounts with role "admin").
 *
 * Lists the demo accounts stored on this device with their role and
 * verification status. The admin can delete an account, but never the
 * one currently signed in.
 *
 * HONESTY: accounts live in SharedPreferences on this device only
 * (demo mode) - no server, no email, no Firebase.
 */
public class AdminActivity extends AppCompatActivity {

    private AuthStore auth;
    private TextView txtStats;
    private TextView txtEmpty;
    private ListView accountsList;
    private List<AuthStore.AccountInfo> accounts = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_admin);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        auth = AuthStore.getInstance(this);

        // Role guard: a simple user must never see the account list.
        if (!AuthStore.ROLE_ADMIN.equals(auth.getCurrentRole())) {
            Toast.makeText(this, getString(R.string.admin_forbidden),
                Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        txtStats = findViewById(R.id.txtStats);
        txtEmpty = findViewById(R.id.txtEmpty);
        accountsList = findViewById(R.id.accountsList);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
    }

    @Override
    protected void onResume() {
        super.onResume();
        refresh();
    }

    /** Rebuilds the account list from the local demo store. */
    private void refresh() {
        accounts = auth.listAccounts();

        int admins = 0;
        int verified = 0;
        for (AuthStore.AccountInfo info : accounts) {
            if (AuthStore.ROLE_ADMIN.equals(info.role)) admins++;
            if (info.verified) verified++;
        }
        txtStats.setText(getString(R.string.admin_stats,
            accounts.size(), admins, verified));

        txtEmpty.setVisibility(accounts.isEmpty() ? View.VISIBLE : View.GONE);
        accountsList.setAdapter(new ArrayAdapter<String>(this,
            android.R.layout.simple_list_item_1) {
            @Override
            public int getCount() {
                return accounts.size();
            }

            @Override
            public View getView(int position, View convertView, ViewGroup parent) {
                return createAccountRow(accounts.get(position));
            }
        });
    }

    /** One account row: name, email, role, verified status + delete. */
    private View createAccountRow(AuthStore.AccountInfo info) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.VERTICAL);
        row.setBackgroundColor(getResources().getColor(R.color.surface_light, getTheme()));
        row.setPadding(dp(16), dp(16), dp(16), dp(16));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        params.setMargins(0, 0, 0, dp(8));
        row.setLayoutParams(params);

        TextView name = new TextView(this);
        name.setText(info.fullName);
        name.setTextSize(15);
        name.setTypeface(null, android.graphics.Typeface.BOLD);
        name.setTextColor(getResources().getColor(R.color.primary_light, getTheme()));
        row.addView(name);

        TextView details = new TextView(this);
        details.setText(info.email
            + "\n" + info.role
            + "  •  " + getString(info.verified ? R.string.verified_yes : R.string.verified_no));
        details.setTextSize(13);
        details.setAlpha(0.7f);
        row.addView(details);

        Button btnDelete = new Button(this);
        btnDelete.setText(getString(R.string.cd_delete_account));
        btnDelete.setAllCaps(false);
        btnDelete.setTextColor(getResources().getColor(R.color.error_light, getTheme()));
        LinearLayout.LayoutParams btnParams = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        btnParams.topMargin = dp(8);
        row.addView(btnDelete, btnParams);

        btnDelete.setOnClickListener(v -> {
            if (info.email.equals(auth.getCurrentEmail())) {
                // Never let the admin delete their own active session.
                Toast.makeText(this, getString(R.string.error_delete_current),
                    Toast.LENGTH_LONG).show();
                return;
            }
            new AlertDialog.Builder(this)
                .setTitle(getString(R.string.delete_account_title, info.fullName))
                .setMessage(getString(R.string.delete_account_message))
                .setPositiveButton(getString(R.string.delete), (d, w) -> {
                    String error = auth.deleteAccount(info.email);
                    if (error != null) {
                        Toast.makeText(this, error, Toast.LENGTH_LONG).show();
                    } else {
                        Toast.makeText(this, getString(R.string.toast_account_deleted),
                            Toast.LENGTH_SHORT).show();
                    }
                    refresh();
                })
                .setNegativeButton(getString(R.string.cancel), null)
                .show();
        });
        return row;
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
