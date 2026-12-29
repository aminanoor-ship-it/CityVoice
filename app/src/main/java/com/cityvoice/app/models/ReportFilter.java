package com.cityvoice.app.models;

import androidx.annotation.Nullable;

/** Search options for a list of reports. A null field means "do not filter by this". */
public class ReportFilter {
    @Nullable public Long userId;
    @Nullable public String status;
    @Nullable public String category;
    @Nullable public String searchText;
    /** 0 means no limit. */
    public int limit;
}
