package com.cityvoice.app.models;

/** A row of the Notifications table. */
public class Notification {
    private final long id;
    private final long userId;
    private final long reportId;
    private final String message;
    private final boolean read;
    private final long createdAt;

    public Notification(long id, long userId, long reportId, String message, boolean read,
                        long createdAt) {
        this.id = id;
        this.userId = userId;
        this.reportId = reportId;
        this.message = message;
        this.read = read;
        this.createdAt = createdAt;
    }

    public long getId() { return id; }
    public long getUserId() { return userId; }
    public long getReportId() { return reportId; }
    public String getMessage() { return message; }
    public boolean isRead() { return read; }
    public long getCreatedAt() { return createdAt; }
}
