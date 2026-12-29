package com.cityvoice.app.activities;

import android.os.Bundle;
import android.util.Log;
import android.view.View;

import androidx.annotation.Nullable;

import com.cityvoice.app.R;
import com.cityvoice.app.adapters.DropdownAdapter;
import com.cityvoice.app.models.Report;
import com.cityvoice.app.models.ReportStatus;
import com.cityvoice.app.models.User;

/** Report details plus the panel that changes the status and adds a response. */
public class AdminReportDetailsActivity extends ReportDetailsActivity {

    @Override
    protected String requiredRole() {
        return User.ROLE_ADMIN;
    }

    @Override
    protected boolean mayOpen(Report report) {
        return true;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!hasAccess()) {
            return;
        }
        views.adminPanel.getRoot().setVisibility(View.VISIBLE);
        views.reporterText.setVisibility(View.VISIBLE);
        views.adminPanel.statusInput.setAdapter(new DropdownAdapter(this, ReportStatus.ALL));
        views.adminPanel.saveUpdateButton.setOnClickListener(v -> saveUpdate());
        Report report = repository.getReport(reportId());
        if (savedInstanceState == null && report != null) {
            views.adminPanel.statusInput.setText(report.getStatus(), false);
        }
    }

    @Nullable
    @Override
    protected Report showReport() {
        Report report = super.showReport();
        if (report != null) {
            views.reporterText.setText(
                    getString(R.string.reported_by, report.getReporterName()));
        }
        return report;
    }

    private void saveUpdate() {
        String status = views.adminPanel.statusInput.getText().toString();
        String response = textOf(views.adminPanel.responseInput);
        boolean updated;
        try {
            updated = repository.updateReport(reportId(), status, response);
        } catch (android.database.SQLException e) {
            Log.e("AdminReportDetails", "Could not update the report", e);
            showMessage(R.string.error_save);
            return;
        }
        if (!check(views.adminPanel.statusLayout, updated, R.string.error_no_change)) {
            return;
        }
        views.adminPanel.responseInput.setText("");
        views.getRoot().clearFocus();
        showReport();
        showMessage(R.string.report_updated);
    }
}
