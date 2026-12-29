package com.cityvoice.app.models;

import androidx.annotation.Nullable;

import java.util.Locale;

/** A row of the Reports table, plus the reporter's name when it is read for display. */
public class Report {
    private long id;
    private long userId;
    private String title;
    private String category;
    private String description;
    @Nullable private String imagePath;
    @Nullable private String locationName;
    @Nullable private Double latitude;
    @Nullable private Double longitude;
    private String status = ReportStatus.PENDING;
    private long createdAt;
    private long updatedAt;
    @Nullable private String reporterName;

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public long getUserId() { return userId; }
    public void setUserId(long userId) { this.userId = userId; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    @Nullable public String getImagePath() { return imagePath; }
    public void setImagePath(@Nullable String imagePath) { this.imagePath = imagePath; }

    @Nullable public String getLocationName() { return locationName; }
    public void setLocationName(@Nullable String locationName) { this.locationName = locationName; }

    @Nullable public Double getLatitude() { return latitude; }
    @Nullable public Double getLongitude() { return longitude; }

    public void setCoordinates(@Nullable Double latitude, @Nullable Double longitude) {
        this.latitude = latitude;
        this.longitude = longitude;
    }

    public boolean hasCoordinates() { return latitude != null && longitude != null; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public long getCreatedAt() { return createdAt; }
    public void setCreatedAt(long createdAt) { this.createdAt = createdAt; }

    public long getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(long updatedAt) { this.updatedAt = updatedAt; }

    @Nullable public String getReporterName() { return reporterName; }
    public void setReporterName(@Nullable String reporterName) { this.reporterName = reporterName; }

    /** Report number shown to people, for example CV-00012. */
    public String getReportNumber() {
        return String.format(Locale.US, "CV-%05d", id);
    }

    /** The typed address, or the coordinates when only GPS was used. */
    public String getDisplayLocation() {
        if (locationName != null && !locationName.isEmpty()) {
            return locationName;
        }
        return hasCoordinates()
                ? String.format(Locale.US, "%.5f, %.5f", latitude, longitude) : "";
    }
}
