package com.cityvoice.app.activities;

import android.content.Intent;
import android.os.Bundle;

import com.cityvoice.app.R;
import com.cityvoice.app.databinding.ActivityProfileBinding;

import java.util.Locale;

/** Shows the user's profile, with links to edit it, open My Reports and log out. */
public class ProfileActivity extends CitizenNavActivity {
    private ActivityProfileBinding views;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!hasAccess()) {
            return;
        }
        views = ActivityProfileBinding.inflate(getLayoutInflater());
        setContentView(views.getRoot());
        setUpBottomNav(views.bottomNav, R.id.nav_profile);
        views.editButton.setOnClickListener(v ->
                startActivity(new Intent(this, EditProfileActivity.class)));
        views.myReportsButton.setOnClickListener(v -> openTab(
                new Intent(this, MyReportsActivity.class)
                        .putExtra(MyReportsActivity.EXTRA_STATUS, MyReportsActivity.ALL)));
        views.logoutButton.setOnClickListener(v -> confirmLogout());
    }

    @Override
    protected void refresh() {
        String name = currentUser.getFullName();
        views.avatarText.setText(name.substring(0, name.offsetByCodePoints(0, 1))
                .toUpperCase(Locale.getDefault()));
        views.nameText.setText(name);
        views.emailText.setText(currentUser.getEmail());
        views.phoneText.setText(currentUser.getPhone());
        views.roleText.setText(R.string.citizen);
        int total = 0;
        for (int count : repository.countByStatus(currentUser.getId()).values()) {
            total += count;
        }
        views.reportCountText.setText(String.valueOf(total));
    }
}
