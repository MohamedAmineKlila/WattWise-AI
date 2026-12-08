package com.wattwise.ai;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.wattwise.ai.authentication.AuthStore;

/**
 * LOGIN (demo mode): checks the email/password against the local store
 * (salted SHA-256, see AuthStore). On success we go to the verification
 * screen if the account is not verified yet, otherwise to the Home screen.
 */
public class LoginActivity extends AppCompatActivity {

    private AuthStore auth;
    private EditText inputEmail;
    private EditText inputPassword;
    private TextView txtError;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_login);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        auth = AuthStore.getInstance(this);
        inputEmail = findViewById(R.id.inputEmail);
        inputPassword = findViewById(R.id.inputPassword);
        txtError = findViewById(R.id.txtError);

        findViewById(R.id.btnLogin).setOnClickListener(v -> login());
        // Top-left return: back to the Welcome screen (or exit if we are root).
        findViewById(R.id.btnBack).setOnClickListener(v -> {
            if (isTaskRoot()) startActivity(new Intent(this, WelcomeActivity.class));
            finish();
        });
        findViewById(R.id.btnForgot).setOnClickListener(v ->
            startActivity(new Intent(this, ForgotPasswordActivity.class)));
        findViewById(R.id.btnGoRegister).setOnClickListener(v -> {
            startActivity(new Intent(this, RegisterActivity.class));
            finish();
        });
    }

    private void login() {
        String email = inputEmail.getText().toString().trim();
        String password = inputPassword.getText().toString();

        if (email.isEmpty() || password.isEmpty()) {
            showError(getString(R.string.error_something_wrong));
            return;
        }
        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            showError(getString(R.string.error_valid_email));
            return;
        }

        String error = auth.login(email, password);
        if (error != null) {
            showError(error);
            return;
        }
        proceed();
    }

    /** After a successful login: verify first if needed, else go home. */
    private void proceed() {
        if (!auth.isEmailVerified()) {
            startActivity(new Intent(this, EmailVerificationActivity.class));
        } else {
            startActivity(new Intent(this, MainActivity.class));
        }
        finish();
    }

    private void showError(String message) {
        txtError.setText(message);
        txtError.setVisibility(View.VISIBLE);
    }
}
