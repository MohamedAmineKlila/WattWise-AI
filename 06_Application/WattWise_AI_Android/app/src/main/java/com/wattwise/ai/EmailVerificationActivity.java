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

import com.wattwise.ai.authentication.AuthStore;

/**
 * EMAIL VERIFICATION (demo mode): no email is sent, the button below
 * activates the account directly on the device - the screen says so.
 */
public class EmailVerificationActivity extends AppCompatActivity {

    private AuthStore auth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_verify_email);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        auth = AuthStore.getInstance(this);
        String email = auth.getCurrentEmail() == null ? "" : auth.getCurrentEmail();

        TextView txtMessage = findViewById(R.id.txtMessage);
        txtMessage.setText(getString(R.string.demo_verify_text, email));

        Button btnVerified = findViewById(R.id.btnVerified);
        btnVerified.setOnClickListener(v -> {
            auth.markVerified();
            Toast.makeText(this, getString(R.string.info_verified_demo),
                Toast.LENGTH_SHORT).show();
            goHome();
        });

        findViewById(R.id.btnLogout).setOnClickListener(v -> {
            auth.logout();
            startActivity(new Intent(this, WelcomeActivity.class));
            finish();
        });
    }

    private void goHome() {
        startActivity(new Intent(this, MainActivity.class));
        finish();
    }
}
