package com.cityvoice.app.activities;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.annotation.Nullable;

import com.cityvoice.app.R;
import com.cityvoice.app.adapters.ReportAdapter;
import com.cityvoice.app.databinding.ActivityMyReportsBinding;
import com.cityvoice.app.models.Report;
import com.cityvoice.app.models.ReportFilter;
import com.cityvoice.app.models.ReportStatus;
import com.cityvoice.app.utils.SimpleTextWatcher;

import java.util.List;

/** Lists the logged-in user's own reports with search and status filters. */
public class MyReportsActivity extends CitizenNavActivity {
    public static final String EXTRA_STATUS = "status";
    public static final String ALL = "all";
    private ActivityMyReportsBinding views;
    private ReportAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!hasAccess()) {
            return;
        }
        views = ActivityMyReportsBinding.inflate(getLayoutInflater());
        setContentView(views.getRoot());
        setUpBottomNav(views.bottomNav, R.id.nav_my_reports);
        adapter = new ReportAdapter(ReportAdapter.Mode.OWN, currentUser.getId(),
                report -> openReport(report.getId()));
        views.reportList.setAdapter(adapter);
        if (savedInstanceState == null) {
            applyStatus(getIntent());
        }
        views.searchInput.addTextChangedListener(new SimpleTextWatcher(this::refresh));
        views.statusChips.setOnCheckedStateChangeListener((group, ids) -> refresh());
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        if (views != null) {
            applyStatus(intent);
        }
    }

    /** Selects the filter that was asked for by a dashboard tile, if any. */
    private void applyStatus(Intent intent) {
        String status = intent.getStringExtra(EXTRA_STATUS);
        if (status == null) {
            return;
        }
        int chip;
        switch (status) {
            case ReportStatus.PENDING:
                chip = R.id.chip_pending;
                break;
            case ReportStatus.IN_PROGRESS:
                chip = R.id.chip_progress;
                break;
            case ReportStatus.RESOLVED:
                chip = R.id.chip_resolved;
                break;
            default:
                chip = R.id.chip_all;
                break;
        }
        views.searchInput.setText("");
        views.statusChips.check(chip);
    }

    @Nullable
    private String selectedStatus() {
        int id = views.statusChips.getCheckedChipId();
        if (id == R.id.chip_pending) {
            return ReportStatus.PENDING;
        } else if (id == R.id.chip_review) {
            return ReportStatus.UNDER_REVIEW;
        } else if (id == R.id.chip_progress) {
            return ReportStatus.IN_PROGRESS;
        } else if (id == R.id.chip_resolved) {
            return ReportStatus.RESOLVED;
        } else if (id == R.id.chip_rejected) {
            return ReportStatus.REJECTED;
        }
        return null;
    }

    @Override
    protected void refresh() {
        ReportFilter filter = new ReportFilter();
        filter.userId = currentUser.getId();
        filter.status = selectedStatus();
        filter.searchText = textOf(views.searchInput);
        List<Report> reports = repository.getReports(filter);
        adapter.setReports(reports);

        boolean filtered = filter.status != null || !filter.searchText.trim().isEmpty();
        views.emptyText.setText(filtered
                ? R.string.no_matching_reports : R.string.no_my_reports);
        views.emptyText.setVisibility(reports.isEmpty() ? View.VISIBLE : View.GONE);
    }
}
