package com.cityvoice.app.adapters;

import android.annotation.SuppressLint;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.cityvoice.app.R;
import com.cityvoice.app.databinding.ItemReportBinding;
import com.cityvoice.app.models.Report;
import com.cityvoice.app.utils.DateUtils;
import com.cityvoice.app.utils.ImageUtils;
import com.cityvoice.app.utils.ReportUi;

import java.util.ArrayList;
import java.util.List;

/** Shows report cards on the citizen and administrator screens. */
public class ReportAdapter extends RecyclerView.Adapter<ReportAdapter.Holder> {
    /** OWN: my reports. COMMUNITY: hides other people's photo and address. ADMIN: adds reporter. */
    public enum Mode { OWN, COMMUNITY, ADMIN }

    public interface OnReportClick {
        void onClick(Report report);
    }

    private final List<Report> reports = new ArrayList<>();
    private final Mode mode;
    private final long currentUserId;
    private final OnReportClick listener;

    public ReportAdapter(Mode mode, long currentUserId, OnReportClick listener) {
        this.mode = mode;
        this.currentUserId = currentUserId;
        this.listener = listener;
    }

    @SuppressLint("NotifyDataSetChanged") // The whole list is replaced after each search.
    public void setReports(List<Report> newReports) {
        reports.clear();
        reports.addAll(newReports);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Holder(ItemReportBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        Report report = reports.get(position);
        ItemReportBinding views = holder.views;
        boolean showPrivate = mode != Mode.COMMUNITY || report.getUserId() == currentUserId;
        int icon = ReportUi.categoryIcon(report.getCategory());

        views.titleText.setText(report.getTitle());
        views.categoryText.setText(report.getCategory());
        views.categoryIcon.setImageResource(icon);
        views.locationText.setText(report.getDisplayLocation());
        views.locationRow.setVisibility(showPrivate ? View.VISIBLE : View.GONE);
        views.dateText.setText(DateUtils.date(report.getCreatedAt()));
        ReportUi.showStatus(views.statusBadge, report.getStatus());

        views.reporterText.setVisibility(mode == Mode.ADMIN ? View.VISIBLE : View.GONE);
        if (mode == Mode.ADMIN) {
            views.reporterText.setText(views.getRoot().getContext().getString(
                    R.string.reported_by, report.getReporterName()));
        }
        views.thumbnail.setContentDescription(views.getRoot().getContext().getString(
                R.string.photo_of_report, report.getTitle()));
        ImageUtils.load(views.thumbnail, showPrivate ? report.getImagePath() : null, 300, icon);
        views.getRoot().setOnClickListener(v -> listener.onClick(report));
    }

    @Override
    public int getItemCount() {
        return reports.size();
    }

    public static class Holder extends RecyclerView.ViewHolder {
        final ItemReportBinding views;

        Holder(ItemReportBinding views) {
            super(views.getRoot());
            this.views = views;
        }
    }
}
