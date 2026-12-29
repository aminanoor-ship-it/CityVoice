package com.cityvoice.app.activities;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.view.View;
import android.widget.EditText;

import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.appcompat.app.AppCompatActivity;

import com.cityvoice.app.R;
import com.cityvoice.app.database.CityVoiceRepository;
import com.cityvoice.app.database.RepositoryProvider;
import com.cityvoice.app.models.User;
import com.cityvoice.app.utils.SessionManager;
import com.cityvoice.app.utils.SimpleTextWatcher;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

/** Shared session checks, messages and form helpers. */
public abstract class BaseActivity extends AppCompatActivity {
    protected CityVoiceRepository repository;
    protected SessionManager session;
    /** The logged-in user, or null on the splash, login and registration screens. */
    @Nullable protected User currentUser;

    /** The role that may open this screen, or null when no login is needed. */
    @Nullable
    protected abstract String requiredRole();

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        repository = RepositoryProvider.get(this);
        session = new SessionManager(this);
        if (requiredRole() != null) {
            loadUser();
        }
    }

    /** Screens call this after super.onCreate() and stop when it returns false. */
    protected boolean hasAccess() {
        return currentUser != null;
    }

    protected void loadUser() {
        currentUser = repository.getUser(session.getUserId());
        if (currentUser == null || !currentUser.getRole().equals(requiredRole())) {
            currentUser = null;
            openLogin();
        }
    }

    protected void openLogin() {
        startActivity(new Intent(this, LoginActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
        finish();
    }

    /** Opens the citizen or the administrator interface, depending on the user's role. */
    protected void openStartScreen(User user) {
        Class<?> screen = user.isAdmin() ? AdminDashboardActivity.class : HomeActivity.class;
        startActivity(new Intent(this, screen)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
        finish();
    }

    protected void confirmLogout() {
        new MaterialAlertDialogBuilder(this)
                .setMessage(R.string.log_out_question)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.log_out, (dialog, which) -> {
                    session.logOut();
                    openLogin();
                })
                .show();
    }

    protected boolean isGone() {
        return isFinishing() || isDestroyed();
    }

    protected void showMessage(@StringRes int message) {
        messageBar(message).show();
    }

    protected Snackbar messageBar(@StringRes int message) {
        Snackbar bar = Snackbar.make(findViewById(android.R.id.content), message,
                Snackbar.LENGTH_LONG);
        View bottomNav = findViewById(R.id.bottom_nav);
        if (bottomNav != null) {
            bar.setAnchorView(bottomNav);
        }
        return bar;
    }

    protected static String textOf(TextInputEditText input) {
        Editable text = input.getText();
        return text == null ? "" : text.toString();
    }

    /**
     * Shows or clears a field error, which also disappears as soon as the user edits the field.
     * Returns true when the field is valid.
     */
    protected boolean check(TextInputLayout layout, boolean valid, @StringRes int error) {
        layout.setError(valid ? null : getString(error));
        EditText input = layout.getEditText();
        if (!valid && input != null && layout.getTag(R.id.tag_clears_error) == null) {
            layout.setTag(R.id.tag_clears_error, true);
            input.addTextChangedListener(new SimpleTextWatcher(() -> layout.setError(null)));
        }
        return valid;
    }
}
