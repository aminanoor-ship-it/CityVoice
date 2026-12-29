package com.cityvoice.app.models;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** The five allowed report statuses, stored as text in SQLite. */
public final class ReportStatus {
    public static final String PENDING = "Pending";
    public static final String UNDER_REVIEW = "Under Review";
    public static final String IN_PROGRESS = "In Progress";
    public static final String RESOLVED = "Resolved";
    public static final String REJECTED = "Rejected";

    public static final List<String> ALL = Collections.unmodifiableList(
            Arrays.asList(PENDING, UNDER_REVIEW, IN_PROGRESS, RESOLVED, REJECTED));

    private ReportStatus() { }
}
