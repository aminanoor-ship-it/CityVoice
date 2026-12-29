package com.cityvoice.app.activities;

import android.os.Bundle;
import android.widget.Toast;

import com.cityvoice.app.R;
import com.cityvoice.app.databinding.ActivityRegisterBinding;
import com.cityvoice.app.models.User;
import com.cityvoice.app.utils.AppExecutors;
import com.cityvoice.app.utils.ValidationUtils;

/** Creates a citizen account in SQLite and logs the new user in. */
public class RegisterActivity extends BaseActivity {
    private ActivityRegisterBinding views;

    @Override
    protected String requiredRole() {
        return null;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        views = ActivityRegisterBinding.inflate(getLayoutInflater());
        setContentView(views.getRoot());
        views.toolbar.setNavigationOnClickListener(v -> finish());
        views.registerButton.setOnClickListener(v -> register());
    }

    private void register() {
        String name = textOf(views.nameInput);
        String email = textOf(views.emailInput);
        String phone = textOf(views.phoneInput);
        String password = textOf(views.passwordInput);

        boolean valid = check(views.nameLayout, ValidationUtils.isValidName(name),
                R.string.error_name);
        valid &= check(views.emailLayout, ValidationUtils.isValidEmail(email),
                R.string.error_email)
                && check(views.emailLayout, !repository.isEmailTaken(email, -1),
                R.string.error_email_taken);
        valid &= check(views.phoneLayout, ValidationUtils.isValidPhone(phone),
                R.string.error_phone)
                && check(views.phoneLayout, !repository.isPhoneTaken(phone, -1),
                R.string.error_phone_taken);
        valid &= check(views.passwordLayout, ValidationUtils.isValidPassword(password),
                R.string.error_password);
        valid &= check(views.confirmLayout, password.equals(textOf(views.confirmInput)),
                R.string.error_password_match);
        if (!valid) {
            showMessage(R.string.error_form);
            return;
        }

        setBusy(true);
        AppExecutors.background(() -> {
            long id = repository.registerCitizen(name, email, phone, password);
            User user = id == -1 ? null : repository.getUser(id);
            AppExecutors.main(() -> {
                if (isGone()) {
                    return;
                }
                setBusy(false);
                if (user == null) {
                    showMessage(R.string.error_save);
                    return;
                }
                session.logIn(user.getId());
                Toast.makeText(this, R.string.registered, Toast.LENGTH_SHORT).show();
                openStartScreen(user);
            });
        });
    }

    private void setBusy(boolean busy) {
        views.registerButton.setEnabled(!busy);
        views.registerButton.setText(busy ? R.string.registering : R.string.register);
    }
}
