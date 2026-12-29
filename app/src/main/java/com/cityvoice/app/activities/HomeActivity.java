package com.cityvoice.app.activities;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.annotation.Nullable;
import androidx.annotation.StringRes;

import com.cityvoice.app.R;
import com.cityvoice.app.adapters.ReportAdapter;
import com.cityvoice.app.databinding.ActivityHomeBinding;
import com.cityvoice.app.databinding.ViewStatBinding;
import com.cityvoice.app.models.Report;
import com.cityvoice.app.models.ReportFilter;
import com.cityvoice.app.models.ReportStatus;

import java.util.List;
import java.util.Map;

/** Citizen dashboard: own report counts and recent community reports. */
public class HomeActivity extends CitizenNavActivity {
    private static final int RECENT_LIMIT = 5;
    private ActivityHomeBinding views;
    private ReportAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!hasAccess()) {
            return;
        }
        views = ActivityHomeBinding.inflate(getLayoutInflater());
        setContentView(views.getRoot());
        setUpBottomNav(views.bottomNav, R.id.nav_home);

        long userId = currentUser.getId();
        adapter = new ReportAdapter(ReportAdapter.Mode.COMMUNITY, userId, report -> {
            if (report.getUserId() == userId) {
                openReport(report.getId());
            } else {
                showMessage(R.string.community_private);
            }
        });
        views.recentList.setAdapter(adapter);
        views.reportButton.setOnClickListener(v -> openTab(ReportProblemActivity.class));
    }

    @Override
    protected void refresh() {
        views.welcomeText.setText(getString(R.string.welcome_user, currentUser.getFirstName()));

        Map<String, Integer> counts = repository.countByStatus(currentUser.getId());
        int total = 0;
        for (int count : counts.values()) {
            total += count;
        }
        showStat(views.statTotal, R.string.total_reports, total, null);
        showStat(views.statPending, R.string.pending, counts.get(ReportStatus.PENDING),
                ReportStatus.PENDING);
        showStat(views.statProgress, R.string.in_progress, counts.get(ReportStatus.IN_PROGRESS),
                ReportStatus.IN_PROGRESS);
        showStat(views.statResolved, R.string.resolved, counts.get(ReportStatus.RESOLVED),
                ReportStatus.RESOLVED);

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
        stat.getRoot().setOnClickListener(v -> openTab(
                new Intent(this, MyReportsActivity.class)
                        .putExtra(MyReportsActivity.EXTRA_STATUS,
                                status == null ? MyReportsActivity.ALL : status)));
    }
}
