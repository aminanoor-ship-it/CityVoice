package com.cityvoice.app.activities;

import android.content.Intent;
import android.os.Bundle;
import android.view.inputmethod.EditorInfo;

import com.cityvoice.app.R;
import com.cityvoice.app.databinding.ActivityLoginBinding;
import com.cityvoice.app.models.User;
import com.cityvoice.app.utils.AppExecutors;

/** Checks the email or phone and the password against SQLite. Used by citizens and admins. */
public class LoginActivity extends BaseActivity {
    private ActivityLoginBinding views;

    @Override
    protected String requiredRole() {
        return null;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        views = ActivityLoginBinding.inflate(getLayoutInflater());
        setContentView(views.getRoot());
        views.loginButton.setOnClickListener(v -> logIn());
        views.registerButton.setOnClickListener(v ->
                startActivity(new Intent(this, RegisterActivity.class)));
        views.passwordInput.setOnEditorActionListener((v, action, event) -> {
            if (action == EditorInfo.IME_ACTION_DONE && views.loginButton.isEnabled()) {
                logIn();
                return true;
            }
            return false;
        });
    }

    private void logIn() {
        String identifier = textOf(views.identifierInput);
        String password = textOf(views.passwordInput);
        boolean valid = check(views.identifierLayout, !identifier.trim().isEmpty(),
                R.string.error_required);
        valid &= check(views.passwordLayout, !password.isEmpty(), R.string.error_required);
        if (!valid) {
            return;
        }
        setBusy(true);
        AppExecutors.background(() -> {
            User user = repository.login(identifier, password);
            AppExecutors.main(() -> {
                if (isGone()) {
                    return;
                }
                setBusy(false);
                if (user == null) {
                    check(views.passwordLayout, false, R.string.error_login);
                } else {
                    session.logIn(user.getId());
                    openStartScreen(user);
                }
            });
        });
    }

    private void setBusy(boolean busy) {
        views.loginButton.setEnabled(!busy);
        views.loginButton.setText(busy ? R.string.logging_in : R.string.log_in);
    }
}
