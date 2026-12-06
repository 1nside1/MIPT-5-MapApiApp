package com.example.mapapiapp;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Patterns;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.FirebaseNetworkException;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException;
import com.google.firebase.auth.FirebaseAuthInvalidUserException;
import com.google.firebase.auth.FirebaseAuthUserCollisionException;
import com.google.firebase.auth.FirebaseAuthWeakPasswordException;

/**
 * Firebase Email/Password authentication screen (Sign In and Registration).
 */
public class LoginActivity extends AppCompatActivity {

    private static final int MIN_PASSWORD_LENGTH = 6;

    private FirebaseAuth firebaseAuth;
    private TextInputLayout tilEmail;
    private TextInputLayout tilPassword;
    private TextInputEditText etEmail;
    private TextInputEditText etPassword;
    private TextView tvAuthError;
    private LinearProgressIndicator progressAuth;
    private MaterialButton btnSignIn;
    private MaterialButton btnRegister;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_login);

        firebaseAuth = FirebaseAuth.getInstance();

        View rootView = findViewById(R.id.loginRoot);
        final int baseLeft = rootView.getPaddingLeft();
        final int baseTop = rootView.getPaddingTop();
        final int baseRight = rootView.getPaddingRight();
        final int baseBottom = rootView.getPaddingBottom();
        ViewCompat.setOnApplyWindowInsetsListener(rootView, (v, insets) -> {
            Insets bars = insets.getInsets(
                    WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.ime());
            v.setPadding(
                    baseLeft + bars.left,
                    baseTop + bars.top,
                    baseRight + bars.right,
                    baseBottom + bars.bottom
            );
            return insets;
        });

        tilEmail = findViewById(R.id.tilEmail);
        tilPassword = findViewById(R.id.tilPassword);
        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        tvAuthError = findViewById(R.id.tvAuthError);
        progressAuth = findViewById(R.id.progressAuth);
        btnSignIn = findViewById(R.id.btnSignIn);
        btnRegister = findViewById(R.id.btnRegister);

        TextWatcher clearErrorWatcher = new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                tilEmail.setError(null);
                tilPassword.setError(null);
                tvAuthError.setVisibility(View.GONE);
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        };
        etEmail.addTextChangedListener(clearErrorWatcher);
        etPassword.addTextChangedListener(clearErrorWatcher);

        etPassword.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                attemptAuth(false);
                return true;
            }
            return false;
        });

        btnSignIn.setOnClickListener(v -> attemptAuth(false));
        btnRegister.setOnClickListener(v -> attemptAuth(true));
    }

    @Override
    protected void onStart() {
        super.onStart();
        if (firebaseAuth.getCurrentUser() != null) {
            navigateToMap();
        }
    }

    private void attemptAuth(boolean isRegistration) {
        String email = getTrimmedText(etEmail);
        String password = getTrimmedText(etPassword);

        if (!validateCredentials(email, password)) {
            return;
        }

        setLoading(true);
        if (isRegistration) {
            firebaseAuth.createUserWithEmailAndPassword(email, password)
                    .addOnCompleteListener(this, task -> {
                        setLoading(false);
                        if (task.isSuccessful() && firebaseAuth.getCurrentUser() != null) {
                            navigateToMap();
                        } else {
                            showAuthError(mapFirebaseException(task.getException()));
                        }
                    });
        } else {
            firebaseAuth.signInWithEmailAndPassword(email, password)
                    .addOnCompleteListener(this, task -> {
                        setLoading(false);
                        if (task.isSuccessful() && firebaseAuth.getCurrentUser() != null) {
                            navigateToMap();
                        } else {
                            showAuthError(mapFirebaseException(task.getException()));
                        }
                    });
        }
    }

    private boolean validateCredentials(String email, String password) {
        boolean valid = true;
        if (email.isEmpty() || !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            tilEmail.setError(getString(R.string.error_invalid_email));
            valid = false;
        }
        if (password.length() < MIN_PASSWORD_LENGTH) {
            tilPassword.setError(getString(R.string.error_short_password, MIN_PASSWORD_LENGTH));
            valid = false;
        }
        return valid;
    }

    private String mapFirebaseException(Exception exception) {
        if (exception instanceof FirebaseNetworkException) {
            return getString(R.string.error_network);
        }
        if (exception instanceof FirebaseAuthWeakPasswordException) {
            return getString(R.string.error_short_password, MIN_PASSWORD_LENGTH);
        }
        if (exception instanceof FirebaseAuthUserCollisionException) {
            return getString(R.string.error_email_in_use);
        }
        if (exception instanceof FirebaseAuthInvalidUserException) {
            return getString(R.string.error_user_not_found);
        }
        if (exception instanceof FirebaseAuthInvalidCredentialsException) {
            return getString(R.string.error_invalid_credentials);
        }
        if (exception != null && exception.getLocalizedMessage() != null) {
            return exception.getLocalizedMessage();
        }
        return getString(R.string.error_auth_generic);
    }

    private void showAuthError(String message) {
        tvAuthError.setText(message);
        tvAuthError.setVisibility(View.VISIBLE);
    }

    private void setLoading(boolean loading) {
        progressAuth.setVisibility(loading ? View.VISIBLE : View.GONE);
        btnSignIn.setEnabled(!loading);
        btnRegister.setEnabled(!loading);
        etEmail.setEnabled(!loading);
        etPassword.setEnabled(!loading);
    }

    private String getTrimmedText(TextInputEditText editText) {
        Editable text = editText.getText();
        return text != null ? text.toString().trim() : "";
    }

    private void navigateToMap() {
        Intent intent = new Intent(this, MapActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
