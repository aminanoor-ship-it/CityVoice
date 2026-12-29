package com.cityvoice.app.activities;

import android.os.Bundle;
import android.view.View;

import com.cityvoice.app.R;
import com.cityvoice.app.adapters.NotificationAdapter;
import com.cityvoice.app.databinding.ActivityNotificationsBinding;
import com.cityvoice.app.models.Notification;

import java.util.List;

/** Lists the user's stored notifications. Opening one marks it as read. */
public class NotificationsActivity extends CitizenNavActivity {
    private ActivityNotificationsBinding views;
    private NotificationAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!hasAccess()) {
            return;
        }
        views = ActivityNotificationsBinding.inflate(getLayoutInflater());
        setContentView(views.getRoot());
        setUpBottomNav(views.bottomNav, R.id.nav_notifications);
        adapter = new NotificationAdapter(notification -> {
            repository.markNotificationRead(notification.getId());
            openReport(notification.getReportId());
        });
        views.notificationList.setAdapter(adapter);
        views.toolbar.setOnMenuItemClickListener(item -> {
            repository.markAllNotificationsRead(currentUser.getId());
            updateBadge();
            refresh();
            showMessage(R.string.all_marked_read);
            return true;
        });
    }

    @Override
    protected void refresh() {
        List<Notification> notifications = repository.getNotifications(currentUser.getId());
        adapter.setNotifications(notifications);
        views.emptyText.setVisibility(notifications.isEmpty() ? View.VISIBLE : View.GONE);
    }
}
