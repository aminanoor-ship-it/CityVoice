package com.cityvoice.app.models;

import androidx.annotation.Nullable;

/** A row of the ReportHistory table. oldStatus is null for the original submission. */
public class ReportHistory {
    private final long id;
    private final long reportId;
    @Nullable private final String oldStatus;
    private final String newStatus;
    @Nullable private final String adminResponse;
    private final long changedAt;

    public ReportHistory(long id, long reportId, @Nullable String oldStatus, String newStatus,
                         @Nullable String adminResponse, long changedAt) {
        this.id = id;
        this.reportId = reportId;
        this.oldStatus = oldStatus;
        this.newStatus = newStatus;
        this.adminResponse = adminResponse;
        this.changedAt = changedAt;
    }

    public long getId() { return id; }
    public long getReportId() { return reportId; }
    @Nullable public String getOldStatus() { return oldStatus; }
    public String getNewStatus() { return newStatus; }
    @Nullable public String getAdminResponse() { return adminResponse; }
    public long getChangedAt() { return changedAt; }
}
