package com.wattwise.ai;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.wattwise.ai.authentication.AuthStore;

/**
 * REGISTER (demo mode): creates the account locally (salted SHA-256) and
 * sends the user to the verification screen (no email is sent - the
 * screen says so honestly).
 */
public class RegisterActivity extends AppCompatActivity {

    private AuthStore auth;
    private EditText inputName;
    private EditText inputEmail;
    private EditText inputPassword;
    private EditText inputConfirm;
    private TextView txtError;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_register);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        auth = AuthStore.getInstance(this);
        inputName = findViewById(R.id.inputName);
        inputEmail = findViewById(R.id.inputEmail);
        inputPassword = findViewById(R.id.inputPassword);
        inputConfirm = findViewById(R.id.inputConfirm);
        txtError = findViewById(R.id.txtError);

        findViewById(R.id.btnRegister).setOnClickListener(v -> register());
        findViewById(R.id.btnGoLogin).setOnClickListener(v -> {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
        });
    }

    private void register() {
        String name = inputName.getText().toString().trim();
        String email = inputEmail.getText().toString().trim();
        String password = inputPassword.getText().toString();
        String confirm = inputConfirm.getText().toString();

        if (name.isEmpty()) {
            showError(getString(R.string.error_full_name));
            return;
        }
        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            showError(getString(R.string.error_valid_email));
            return;
        }
        if (password.length() < 6) {
            showError(getString(R.string.error_password_min));
            return;
        }
        if (!password.equals(confirm)) {
            showError(getString(R.string.error_passwords_dont_match));
            return;
        }

        String error = auth.register(name, email, password);
        if (error != null) {
            showError(error);
            return;
        }
        Toast.makeText(this, getString(R.string.info_demo_register), Toast.LENGTH_LONG).show();
        startActivity(new Intent(this, EmailVerificationActivity.class));
        finish();
    }

    private void showError(String message) {
        txtError.setText(message);
        txtError.setVisibility(View.VISIBLE);
    }
}
