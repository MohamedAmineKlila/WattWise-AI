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
 * FORGOT PASSWORD (demo mode, two steps in one screen):
 *   step 1 - find the account by email
 *   step 2 - choose a new password (new salted SHA-256 hash, the old
 *            password stops working immediately)
 * No email is sent - the screen says so honestly (demo mode).
 */
public class ForgotPasswordActivity extends AppCompatActivity {

    /** Steps of the flow (same idea as the Kotlin version). */
    private enum Stage { FIND_ACCOUNT, CHOOSE_PASSWORD, DONE }

    private AuthStore auth;
    private Stage stage = Stage.FIND_ACCOUNT;

    private TextView txtStep;
    private EditText inputEmail;
    private EditText inputNewPassword;
    private EditText inputConfirm;
    private TextView txtError;
    private Button btnContinue;
    private Button btnBackToLogin;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_forgot_password);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        auth = AuthStore.getInstance(this);
        txtStep = findViewById(R.id.txtStep);
        inputEmail = findViewById(R.id.inputEmail);
        inputNewPassword = findViewById(R.id.inputNewPassword);
        inputConfirm = findViewById(R.id.inputConfirm);
        txtError = findViewById(R.id.txtError);
        btnContinue = findViewById(R.id.btnContinue);
        btnBackToLogin = findViewById(R.id.btnBackToLogin);

        btnContinue.setOnClickListener(v -> onNext());
        btnBackToLogin.setOnClickListener(v -> {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
        });
        showStage();
    }

    /** Shows the fields and labels of the current step. */
    private void showStage() {
        txtError.setVisibility(View.GONE);
        inputNewPassword.setVisibility(View.GONE);
        inputConfirm.setVisibility(View.GONE);
        btnBackToLogin.setVisibility(View.GONE);

        if (stage == Stage.FIND_ACCOUNT) {
            txtStep.setText(getString(R.string.forgot_step1));
            inputEmail.setVisibility(View.VISIBLE);
            btnContinue.setText(getString(R.string.continue_label));
        } else if (stage == Stage.CHOOSE_PASSWORD) {
            txtStep.setText(getString(R.string.forgot_step2));
            inputEmail.setVisibility(View.GONE);
            inputNewPassword.setVisibility(View.VISIBLE);
            inputConfirm.setVisibility(View.VISIBLE);
            btnContinue.setText(getString(R.string.reset_password_action));
        } else { // DONE
            txtStep.setText(getString(R.string.forgot_done_title));
            inputEmail.setVisibility(View.GONE);
            inputNewPassword.setVisibility(View.GONE);
            inputConfirm.setVisibility(View.GONE);
            btnContinue.setText(getString(R.string.return_login));
            btnBackToLogin.setVisibility(View.GONE);
        }
    }

    private void onNext() {
        if (stage == Stage.FIND_ACCOUNT) {
            String email = inputEmail.getText().toString().trim();
            if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                showError(getString(R.string.error_valid_email));
                return;
            }
            if (!auth.accountExists(email)) {
                showError(getString(R.string.error_no_demo_account));
                return;
            }
            Toast.makeText(this, getString(R.string.info_demo_account_found),
                Toast.LENGTH_SHORT).show();
            stage = Stage.CHOOSE_PASSWORD;
            showStage();
        } else if (stage == Stage.CHOOSE_PASSWORD) {
            String email = inputEmail.getText().toString().trim();
            String password = inputNewPassword.getText().toString();
            String confirm = inputConfirm.getText().toString();
            if (password.length() < 6) {
                showError(getString(R.string.error_password_min));
                return;
            }
            if (!password.equals(confirm)) {
                showError(getString(R.string.error_passwords_dont_match));
                return;
            }
            String error = auth.resetPassword(email, password);
            if (error != null) {
                showError(error);
                return;
            }
            Toast.makeText(this, getString(R.string.info_password_reset_demo),
                Toast.LENGTH_LONG).show();
            stage = Stage.DONE;
            showStage();
        } else { // DONE -> back to login
            startActivity(new Intent(this, LoginActivity.class));
            finish();
        }
    }

    private void showError(String message) {
        txtError.setText(message);
        txtError.setVisibility(View.VISIBLE);
    }
}
