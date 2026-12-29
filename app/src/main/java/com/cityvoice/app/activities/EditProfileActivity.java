package com.cityvoice.app.activities;

import android.os.Bundle;
import android.widget.Toast;

import com.cityvoice.app.R;
import com.cityvoice.app.databinding.ActivityEditProfileBinding;
import com.cityvoice.app.models.User;
import com.cityvoice.app.utils.AppExecutors;
import com.cityvoice.app.utils.ValidationUtils;

/** Edits name, email and phone, and optionally the password. */
public class EditProfileActivity extends BaseActivity {
    private ActivityEditProfileBinding views;

    @Override
    protected String requiredRole() {
        return User.ROLE_CITIZEN;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!hasAccess()) {
            return;
        }
        views = ActivityEditProfileBinding.inflate(getLayoutInflater());
        setContentView(views.getRoot());
        views.toolbar.setNavigationOnClickListener(v -> finish());
        views.saveButton.setOnClickListener(v -> save());
        if (savedInstanceState == null) {
            views.nameInput.setText(currentUser.getFullName());
            views.emailInput.setText(currentUser.getEmail());
            views.phoneInput.setText(currentUser.getPhone());
        }
    }

    private void save() {
        long id = currentUser.getId();
        String name = textOf(views.nameInput);
        String email = textOf(views.emailInput);
        String phone = textOf(views.phoneInput);
        String current = textOf(views.currentPasswordInput);
        String password = textOf(views.newPasswordInput);
        String confirm = textOf(views.confirmInput);
        boolean changePassword = !(current + password + confirm).isEmpty();

        boolean valid = check(views.nameLayout, ValidationUtils.isValidName(name),
                R.string.error_name);
        valid &= check(views.emailLayout, ValidationUtils.isValidEmail(email),
                R.string.error_email)
                && check(views.emailLayout, !repository.isEmailTaken(email, id),
                R.string.error_email_taken);
        valid &= check(views.phoneLayout, ValidationUtils.isValidPhone(phone),
                R.string.error_phone)
                && check(views.phoneLayout, !repository.isPhoneTaken(phone, id),
                R.string.error_phone_taken);
        valid &= check(views.currentPasswordLayout, !changePassword || !current.isEmpty(),
                R.string.error_required);
        valid &= check(views.newPasswordLayout,
                !changePassword || ValidationUtils.isValidPassword(password),
                R.string.error_password);
        valid &= check(views.confirmLayout, password.equals(confirm),
                R.string.error_password_match);
        if (!valid) {
            showMessage(R.string.error_form);
            return;
        }

        setBusy(true);
        AppExecutors.background(() -> {
            // The password goes first, so a wrong one leaves the whole profile unchanged.
            boolean passwordSaved = !changePassword
                    || repository.changePassword(id, current, password);
            boolean profileSaved = passwordSaved
                    && repository.updateProfile(id, name, email, phone);
            AppExecutors.main(() -> {
                if (isGone()) {
                    return;
                }
                setBusy(false);
                if (!passwordSaved) {
                    check(views.currentPasswordLayout, false, R.string.error_current_password);
                    showMessage(R.string.error_form);
                } else if (!profileSaved) {
                    showMessage(R.string.error_save);
                } else {
                    Toast.makeText(this, R.string.profile_saved, Toast.LENGTH_SHORT).show();
                    finish();
                }
            });
        });
    }

    private void setBusy(boolean busy) {
        views.saveButton.setEnabled(!busy);
        views.saveButton.setText(busy ? R.string.saving : R.string.save_changes);
    }
}
