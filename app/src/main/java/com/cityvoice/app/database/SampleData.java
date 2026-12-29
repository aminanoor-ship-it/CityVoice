package com.cityvoice.app.database;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;

import androidx.annotation.Nullable;

import com.cityvoice.app.R;
import com.cityvoice.app.models.Report;
import com.cityvoice.app.models.ReportCategory;
import com.cityvoice.app.models.ReportStatus;
import com.cityvoice.app.models.User;
import com.cityvoice.app.utils.ImageUtils;

import java.util.concurrent.TimeUnit;

/**
 * Demo accounts and reports added when the database is first created.
 * Remove the call in DatabaseHelper.onCreate() before publishing a real version.
 */
final class SampleData {
    private static final String CITIZEN_PASSWORD = "Citizen@123";
    private static final String ADMIN_PASSWORD = "Admin@123";

    private SampleData() { }

    static void insert(Context context, SQLiteDatabase db) {
        DatabaseHelper.insertUser(db, "City Administrator", "admin@cityvoice.local",
                "0500000001", ADMIN_PASSWORD, User.ROLE_ADMIN);
        long citizen = DatabaseHelper.insertUser(db, "Demo Citizen", "citizen@cityvoice.local",
                "0500000002", CITIZEN_PASSWORD, User.ROLE_CITIZEN);
        long neighbour = DatabaseHelper.insertUser(db, "Demo Neighbour",
                "neighbour@cityvoice.local", "0500000003", CITIZEN_PASSWORD, User.ROLE_CITIZEN);

        add(context, db, citizen, "Large pothole near the school", ReportCategory.ROADS,
                "A deep pothole has opened in the right lane beside the school gate. "
                        + "Cars swerve around it at drop-off time.",
                "roads.jpg", "School Road, near the main gate", 24.7136, 46.6753, 9,
                "Repair crew scheduled for this week.",
                ReportStatus.UNDER_REVIEW, ReportStatus.IN_PROGRESS);
        add(context, db, citizen, "Garbage not collected for a week", ReportCategory.GARBAGE,
                "The containers at the end of the street are overflowing and bags are "
                        + "piling up on the pavement.",
                "garbage.jpg", "Market Street, block 4", null, null, 14,
                "The area was cleaned and the collection route was corrected.",
                ReportStatus.UNDER_REVIEW, ReportStatus.IN_PROGRESS, ReportStatus.RESOLVED);
        add(context, db, citizen, "Streetlight out at the crossing", ReportCategory.STREETLIGHTS,
                "The light above the pedestrian crossing has been off for three nights.",
                "streetlight.jpg", "Park Avenue crossing", 24.7201, 46.6812, 1, null);
        add(context, db, citizen, "Request to repaint a private wall", ReportCategory.OTHER,
                "The outer wall of a house on the corner needs new paint.",
                null, "Garden Street 12", null, null, 20,
                "This is private property, so the city cannot carry out the work.",
                ReportStatus.REJECTED);
        add(context, db, neighbour, "Water leaking onto the pavement", ReportCategory.WATER,
                "Clean water has been leaking from under the pavement since yesterday morning.",
                "water.jpg", "Lake Road, beside the pharmacy", 24.7082, 46.6690, 3, null,
                ReportStatus.UNDER_REVIEW);
        add(context, db, neighbour, "Blocked drain floods the street", ReportCategory.DRAINAGE,
                "The drain is full of leaves, so the street floods after light rain.",
                "drainage.jpg", "Station Street, bus stop 7", null, null, 2, null);
    }

    /** Adds one report and walks it through the given statuses, one step at a time. */
    private static void add(Context context, SQLiteDatabase db, long userId, String title,
                            String category, String description, @Nullable String asset,
                            String location, @Nullable Double latitude,
                            @Nullable Double longitude, int daysAgo,
                            @Nullable String finalResponse, String... laterStatuses) {
        long created = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(daysAgo);
        long step = TimeUnit.DAYS.toMillis(daysAgo) / (laterStatuses.length + 1);

        Report report = new Report();
        report.setUserId(userId);
        report.setTitle(title);
        report.setCategory(category);
        report.setDescription(description);
        report.setImagePath(asset == null ? null : ImageUtils.copySample(context, asset));
        report.setLocationName(location);
        report.setCoordinates(latitude, longitude);
        report.setStatus(laterStatuses.length == 0
                ? ReportStatus.PENDING : laterStatuses[laterStatuses.length - 1]);
        report.setCreatedAt(created);
        report.setUpdatedAt(created + step * laterStatuses.length);
        long id = DatabaseHelper.insertReport(db, report);

        DatabaseHelper.insertHistory(db, id, null, ReportStatus.PENDING, null, created);
        DatabaseHelper.insertNotification(db, userId, id,
                context.getString(R.string.notification_received, title), true, created);
        String previous = ReportStatus.PENDING;
        for (int i = 0; i < laterStatuses.length; i++) {
            boolean last = i == laterStatuses.length - 1;
            long time = created + step * (i + 1);
            DatabaseHelper.insertHistory(db, id, previous, laterStatuses[i],
                    last ? finalResponse : null, time);
            DatabaseHelper.insertNotification(db, userId, id, context.getString(
                    DatabaseHelper.messageForStatus(laterStatuses[i]), title), !last, time);
            previous = laterStatuses[i];
        }
    }
}
