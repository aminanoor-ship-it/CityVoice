package com.cityvoice.app.activities;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.annotation.Nullable;

import com.cityvoice.app.R;
import com.cityvoice.app.adapters.HistoryAdapter;
import com.cityvoice.app.databinding.ActivityReportDetailsBinding;
import com.cityvoice.app.models.Report;
import com.cityvoice.app.models.User;
import com.cityvoice.app.utils.DateUtils;
import com.cityvoice.app.utils.ImageUtils;
import com.cityvoice.app.utils.ReportUi;

/** Shows one report and its status history. Citizens can open only their own reports. */
public class ReportDetailsActivity extends BaseActivity {
    public static final String EXTRA_REPORT_ID = "report_id";
    protected ActivityReportDetailsBinding views;
    private HistoryAdapter historyAdapter;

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
        views = ActivityReportDetailsBinding.inflate(getLayoutInflater());
        setContentView(views.getRoot());
        views.toolbar.setNavigationOnClickListener(v -> finish());
        historyAdapter = new HistoryAdapter();
        views.historyList.setAdapter(historyAdapter);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (hasAccess()) {
            showReport();
        }
    }

    protected long reportId() {
        return getIntent().getLongExtra(EXTRA_REPORT_ID, -1);
    }

    protected boolean mayOpen(Report report) {
        return report.getUserId() == currentUser.getId();
    }

    /** Loads and displays the report. Returns null after closing the screen if not allowed. */
    @Nullable
    protected Report showReport() {
        Report report = repository.getReport(reportId());
        if (report == null || !mayOpen(report)) {
            Toast.makeText(this, R.string.report_not_found, Toast.LENGTH_LONG).show();
            finish();
            return null;
        }
        views.numberText.setText(report.getReportNumber());
        views.titleText.setText(report.getTitle());
        views.descriptionText.setText(report.getDescription());
        views.categoryText.setText(report.getCategory());
        views.locationText.setText(report.getDisplayLocation());
        views.dateText.setText(DateUtils.dateTime(report.getCreatedAt()));
        ReportUi.showStatus(views.statusBadge, report.getStatus());

        views.coordinatesText.setVisibility(report.hasCoordinates() ? View.VISIBLE : View.GONE);
        if (report.hasCoordinates()) {
            views.coordinatesText.setText(getString(R.string.coordinates,
                    report.getLatitude(), report.getLongitude()));
        }

        String path = report.getImagePath();
        int photoVisibility = path == null ? View.GONE : View.VISIBLE;
        views.photo.setVisibility(photoVisibility);
        views.photoHint.setVisibility(photoVisibility);
        if (path != null) {
            ImageUtils.load(views.photo, path, 1000, ReportUi.categoryIcon(report.getCategory()));
            views.photo.setOnClickListener(v -> startActivity(
                    new Intent(this, PhotoViewerActivity.class)
                            .putExtra(PhotoViewerActivity.EXTRA_PATH, path)));
        }
        historyAdapter.setHistory(repository.getHistory(report.getId()));
        return report;
    }
}
