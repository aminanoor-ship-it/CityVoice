package com.cityvoice.app.activities;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.annotation.Nullable;

import com.cityvoice.app.R;
import com.cityvoice.app.adapters.DropdownAdapter;
import com.cityvoice.app.adapters.ReportAdapter;
import com.cityvoice.app.databinding.ActivityAdminReportsBinding;
import com.cityvoice.app.models.Report;
import com.cityvoice.app.models.ReportCategory;
import com.cityvoice.app.models.ReportFilter;
import com.cityvoice.app.models.ReportStatus;
import com.cityvoice.app.models.User;
import com.cityvoice.app.utils.SimpleTextWatcher;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;

import java.util.ArrayList;
import java.util.List;

/** Every report on the device, with search and with category and status filters. */
public class AdminReportsActivity extends BaseActivity {
    public static final String EXTRA_STATUS = "status";
    public static final String EXTRA_CATEGORY = "category";
    private ActivityAdminReportsBinding views;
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
        views = ActivityAdminReportsBinding.inflate(getLayoutInflater());
        setContentView(views.getRoot());
        views.toolbar.setNavigationOnClickListener(v -> finish());
        adapter = new ReportAdapter(ReportAdapter.Mode.ADMIN, currentUser.getId(), report ->
                startActivity(new Intent(this, AdminReportDetailsActivity.class)
                        .putExtra(ReportDetailsActivity.EXTRA_REPORT_ID, report.getId())));
        views.reportList.setAdapter(adapter);

        setUpFilter(views.categoryInput, getString(R.string.all_categories), ReportCategory.ALL,
                getIntent().getStringExtra(EXTRA_CATEGORY));
        setUpFilter(views.statusInput, getString(R.string.all_statuses), ReportStatus.ALL,
                getIntent().getStringExtra(EXTRA_STATUS));
        views.searchInput.addTextChangedListener(new SimpleTextWatcher(this::refresh));
    }

    private void setUpFilter(MaterialAutoCompleteTextView input, String allLabel,
                             List<String> values, @Nullable String selected) {
        List<String> options = new ArrayList<>();
        options.add(allLabel);
        options.addAll(values);
        input.setAdapter(new DropdownAdapter(this, options));
        input.setText(selected == null ? allLabel : selected, false);
        input.setOnItemClickListener((parent, view, position, id) -> refresh());
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (hasAccess()) {
            refresh();
        }
    }

    private void refresh() {
        String category = views.categoryInput.getText().toString();
        String status = views.statusInput.getText().toString();
        ReportFilter filter = new ReportFilter();
        filter.category = ReportCategory.ALL.contains(category) ? category : null;
        filter.status = ReportStatus.ALL.contains(status) ? status : null;
        filter.searchText = textOf(views.searchInput);

        List<Report> reports = repository.getReports(filter);
        adapter.setReports(reports);
        views.resultCount.setText(getResources().getQuantityString(
                R.plurals.reports_found, reports.size(), reports.size()));
        views.emptyText.setVisibility(reports.isEmpty() ? View.VISIBLE : View.GONE);
    }
}
