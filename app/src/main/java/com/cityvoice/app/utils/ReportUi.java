package com.cityvoice.app.utils;

import android.content.res.ColorStateList;
import android.widget.TextView;

import androidx.annotation.DrawableRes;
import androidx.core.content.ContextCompat;

import com.cityvoice.app.R;
import com.cityvoice.app.models.ReportCategory;
import com.cityvoice.app.models.ReportStatus;

/** Colors and icons for statuses and categories. */
public final class ReportUi {
    private ReportUi() { }

    public static void showStatus(TextView badge, String status) {
        int background;
        int text;
        switch (status) {
            case ReportStatus.UNDER_REVIEW:
                background = R.color.status_review_bg;
                text = R.color.status_review;
                break;
            case ReportStatus.IN_PROGRESS:
                background = R.color.status_progress_bg;
                text = R.color.status_progress;
                break;
            case ReportStatus.RESOLVED:
                background = R.color.status_resolved_bg;
                text = R.color.status_resolved;
                break;
            case ReportStatus.REJECTED:
                background = R.color.status_rejected_bg;
                text = R.color.status_rejected;
                break;
            default:
                background = R.color.status_pending_bg;
                text = R.color.status_pending;
                break;
        }
        badge.setText(status);
        badge.setTextColor(ContextCompat.getColor(badge.getContext(), text));
        badge.setBackgroundTintList(ColorStateList.valueOf(
                ContextCompat.getColor(badge.getContext(), background)));
    }

    @DrawableRes
    public static int categoryIcon(String category) {
        switch (category) {
            case ReportCategory.ROADS:
                return R.drawable.ic_category_road;
            case ReportCategory.GARBAGE:
                return R.drawable.ic_category_garbage;
            case ReportCategory.STREETLIGHTS:
                return R.drawable.ic_category_light;
            case ReportCategory.WATER:
                return R.drawable.ic_category_water;
            case ReportCategory.DRAINAGE:
                return R.drawable.ic_category_drainage;
            default:
                return R.drawable.ic_category_other;
        }
    }
}
