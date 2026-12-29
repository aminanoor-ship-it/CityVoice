package com.cityvoice.app.models;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** The allowed problem categories, stored as text in SQLite. */
public final class ReportCategory {
    public static final String ROADS = "Damaged Roads";
    public static final String GARBAGE = "Garbage Collection";
    public static final String STREETLIGHTS = "Broken Streetlights";
    public static final String WATER = "Water Problems";
    public static final String DRAINAGE = "Drainage";
    public static final String OTHER = "Other";

    public static final List<String> ALL = Collections.unmodifiableList(
            Arrays.asList(ROADS, GARBAGE, STREETLIGHTS, WATER, DRAINAGE, OTHER));

    private ReportCategory() { }
}
