package com.cityvoice.app.activities;

import android.content.Intent;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.IdRes;

import com.cityvoice.app.R;
import com.cityvoice.app.models.User;
import com.google.android.material.badge.BadgeDrawable;
import com.google.android.material.bottomnavigation.BottomNavigationView;

/** Base of the five citizen screens that share the bottom navigation. */
public abstract class CitizenNavActivity extends BaseActivity {
    private BottomNavigationView bottomNav;
    @IdRes private int selectedItem;

    @Override
    protected String requiredRole() {
        return User.ROLE_CITIZEN;
    }

    protected void setUpBottomNav(BottomNavigationView view, @IdRes int selected) {
        bottomNav = view;
        selectedItem = selected;
        bottomNav.setSelectedItemId(selected);
        bottomNav.setOnItemSelectedListener(item -> {
            if (item.getItemId() == selectedItem) {
                return true;
            }
            openTab(screenFor(item.getItemId()));
            return false; // This screen keeps its own tab highlighted.
        });
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (selectedItem == R.id.nav_home) {
                    moveTaskToBack(true);
                } else {
                    openTab(HomeActivity.class);
                }
            }
        });
    }

    private static Class<?> screenFor(@IdRes int itemId) {
        if (itemId == R.id.nav_report) {
            return ReportProblemActivity.class;
        } else if (itemId == R.id.nav_my_reports) {
            return MyReportsActivity.class;
        } else if (itemId == R.id.nav_notifications) {
            return NotificationsActivity.class;
        } else if (itemId == R.id.nav_profile) {
            return ProfileActivity.class;
        }
        return HomeActivity.class;
    }

    /** Reuses a tab that is already open, so an unfinished report form keeps its content. */
    protected void openTab(Class<?> screen) {
        openTab(new Intent(this, screen));
    }

    protected void openTab(Intent intent) {
        startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT
                | Intent.FLAG_ACTIVITY_NO_ANIMATION));
    }

    protected void openReport(long reportId) {
        startActivity(new Intent(this, ReportDetailsActivity.class)
                .putExtra(ReportDetailsActivity.EXTRA_REPORT_ID, reportId));
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (hasAccess()) {
            loadUser(); // Picks up profile edits made on another screen.
        }
        if (hasAccess()) {
            updateBadge();
            refresh();
        }
    }

    protected void updateBadge() {
        int unread = repository.countUnreadNotifications(currentUser.getId());
        if (unread == 0) {
            bottomNav.removeBadge(R.id.nav_notifications);
        } else {
            BadgeDrawable badge = bottomNav.getOrCreateBadge(R.id.nav_notifications);
            badge.setNumber(unread);
        }
    }

    /** Reloads the content each time the screen becomes visible. */
    protected abstract void refresh();
}
