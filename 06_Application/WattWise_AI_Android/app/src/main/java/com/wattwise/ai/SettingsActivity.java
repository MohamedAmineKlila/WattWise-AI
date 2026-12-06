package com.wattwise.ai;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.wattwise.ai.ai.AiClient;
import com.wattwise.ai.data.DataExporter;
import com.wattwise.ai.data.TariffStore;
import com.wattwise.ai.data.WattWiseDb;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

/**
 * SETTINGS:
 *  - AI status: honestly reports whether a cloud AI API key is
 *    configured (it is NOT by default - see AI_SETUP.md) or that the
 *    app runs in local mode.
 *  - Language note (the app follows the system language EN/FR).
 *  - Export: writes every room, appliance and the tariff into a TXT
 *    file (a readable copy of the SQLite database).
 *  - Log out.
 */
public class SettingsActivity extends AppCompatActivity {

    private WattWiseDb db;
    private TariffStore tariffStore;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_settings);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        db = new WattWiseDb(this);
        tariffStore = TariffStore.getInstance(this);

        // ---- AI status (honest: cloud AI if a key exists, else local mode) ----
        TextView txtAiStatus = findViewById(R.id.txtAiStatus);
        if (AiClient.isConfigured()) {
            txtAiStatus.setText("Cloud AI configured - the assistant may use the cloud model. "
                + "Answers are labelled accordingly.");
        } else {
            txtAiStatus.setText(getString(R.string.ai_not_configured) + "\n\n"
                + getString(R.string.ai_config_hint));
        }

        // ---- Language: the app follows the system locale (EN / FR) ----
        TextView txtLanguage = findViewById(R.id.txtLanguage);
        String lang = Locale.getDefault().getLanguage();
        txtLanguage.setText("fr".equals(lang)
            ? getString(R.string.lang_french) : getString(R.string.lang_english));

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        findViewById(R.id.btnExport).setOnClickListener(v -> export());
        findViewById(R.id.btnNotifications).setOnClickListener(v ->
            startActivity(new Intent(this, NotificationSettingsActivity.class)));
        findViewById(R.id.btnLogout).setOnClickListener(v -> {
            com.wattwise.ai.authentication.AuthStore.getInstance(this).logout();
            Toast.makeText(this, getString(R.string.info_logged_out),
                Toast.LENGTH_SHORT).show();
            startActivity(new Intent(this, WelcomeActivity.class));
            finish();
        });
    }

    /**
     * Writes the TXT export into the app's own external files folder
     * (no permission needed) and shows the path in a Toast.
     */
    private void export() {
        try {
            long now = System.currentTimeMillis();
            String text = DataExporter.buildText(db.getAllRooms(), db.getAllAppliances(),
                tariffStore.getConfig(), now);
            File dir = getExternalFilesDir(null);
            if (dir == null) dir = getFilesDir();
            File file = new File(dir, DataExporter.suggestedFileName(now));
            try (FileOutputStream out = new FileOutputStream(file)) {
                out.write(text.getBytes(StandardCharsets.UTF_8));
            }
            Toast.makeText(this, getString(R.string.export_done, file.getAbsolutePath()),
                Toast.LENGTH_LONG).show();
        } catch (IOException e) {
            Toast.makeText(this, getString(R.string.export_failed, e.getMessage()),
                Toast.LENGTH_LONG).show();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (db != null) db.close();
    }
}
