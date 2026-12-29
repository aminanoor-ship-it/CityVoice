package com.cityvoice.app.activities;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.annotation.Nullable;
import androidx.annotation.StringRes;

import com.cityvoice.app.R;
import com.cityvoice.app.adapters.ReportAdapter;
import com.cityvoice.app.databinding.ActivityAdminDashboardBinding;
import com.cityvoice.app.databinding.ViewCategoryStatBinding;
import com.cityvoice.app.databinding.ViewStatBinding;
import com.cityvoice.app.models.Report;
import com.cityvoice.app.models.ReportFilter;
import com.cityvoice.app.models.ReportStatus;
import com.cityvoice.app.models.User;
import com.cityvoice.app.utils.ReportUi;

import java.util.List;
import java.util.Map;

/** Administrator start screen: statistics for every report on the device. */
public class AdminDashboardActivity extends BaseActivity {
    private static final int RECENT_LIMIT = 5;
    private ActivityAdminDashboardBinding views;
    private ReportAdapter adapter;

    @Override
    protected String requiredRole() {
        return User.ROLE_ADMIN;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!hasAccess()) {
            return;
        }
        views = ActivityAdminDashboardBinding.inflate(getLayoutInflater());
        setContentView(views.getRoot());
        views.adminText.setText(getString(R.string.admin_welcome, currentUser.getFullName()));
        views.toolbar.setOnMenuItemClickListener(item -> {
            confirmLogout();
            return true;
        });
        views.allReportsButton.setOnClickListener(v -> openReports(null, null));
        adapter = new ReportAdapter(ReportAdapter.Mode.ADMIN, currentUser.getId(), report ->
                startActivity(new Intent(this, AdminReportDetailsActivity.class)
                        .putExtra(ReportDetailsActivity.EXTRA_REPORT_ID, report.getId())));
        views.recentList.setAdapter(adapter);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (hasAccess()) {
            showStatistics();
        }
    }

    private void showStatistics() {
        Map<String, Integer> counts = repository.countByStatus(null);
        int total = 0;
        for (int count : counts.values()) {
            total += count;
        }
        showStat(views.statTotal, R.string.total_reports, total, null);
        showStat(views.statPending, R.string.pending, counts.get(ReportStatus.PENDING),
                ReportStatus.PENDING);
        showStat(views.statReview, R.string.under_review, counts.get(ReportStatus.UNDER_REVIEW),
                ReportStatus.UNDER_REVIEW);
        showStat(views.statProgress, R.string.in_progress, counts.get(ReportStatus.IN_PROGRESS),
                ReportStatus.IN_PROGRESS);
        showStat(views.statResolved, R.string.resolved, counts.get(ReportStatus.RESOLVED),
                ReportStatus.RESOLVED);
        showStat(views.statRejected, R.string.rejected, counts.get(ReportStatus.REJECTED),
                ReportStatus.REJECTED);

        views.categoryStats.removeAllViews();
        for (Map.Entry<String, Integer> entry : repository.countByCategory().entrySet()) {
            ViewCategoryStatBinding row = ViewCategoryStatBinding.inflate(
                    getLayoutInflater(), views.categoryStats, true);
            row.categoryIcon.setImageResource(ReportUi.categoryIcon(entry.getKey()));
            row.categoryName.setText(entry.getKey());
            row.categoryCount.setText(String.valueOf(entry.getValue()));
            row.categoryBar.setMax(Math.max(total, 1));
            row.categoryBar.setProgress(entry.getValue());
            row.getRoot().setOnClickListener(v -> openReports(null, entry.getKey()));
        }

        ReportFilter filter = new ReportFilter();
        filter.limit = RECENT_LIMIT;
        List<Report> recent = repository.getReports(filter);
        adapter.setReports(recent);
        views.emptyText.setVisibility(recent.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void showStat(ViewStatBinding stat, @StringRes int label, int value,
                          @Nullable String status) {
        stat.statLabel.setText(label);
        stat.statValue.setText(String.valueOf(value));
        stat.getRoot().setOnClickListener(v -> openReports(status, null));
    }

    private void openReports(@Nullable String status, @Nullable String category) {
        startActivity(new Intent(this, AdminReportsActivity.class)
                .putExtra(AdminReportsActivity.EXTRA_STATUS, status)
                .putExtra(AdminReportsActivity.EXTRA_CATEGORY, category));
    }
}
