package com.cityvoice.app.database;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import androidx.annotation.Nullable;

import com.cityvoice.app.R;
import com.cityvoice.app.models.Notification;
import com.cityvoice.app.models.Report;
import com.cityvoice.app.models.ReportCategory;
import com.cityvoice.app.models.ReportFilter;
import com.cityvoice.app.models.ReportHistory;
import com.cityvoice.app.models.ReportStatus;
import com.cityvoice.app.models.User;
import com.cityvoice.app.utils.PasswordUtils;
import com.cityvoice.app.utils.ValidationUtils;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Creates the CityVoiceDB SQLite database and performs every read and write on it. */
public class DatabaseHelper extends SQLiteOpenHelper implements CityVoiceRepository {
    public static final String DATABASE_NAME = "CityVoiceDB";
    private static final int DATABASE_VERSION = 1;

    static final String TABLE_USERS = "Users";
    static final String TABLE_REPORTS = "Reports";
    static final String TABLE_HISTORY = "ReportHistory";
    static final String TABLE_NOTIFICATIONS = "Notifications";

    private static final String REPORT_SELECT =
            "SELECT r.*, u.full_name AS reporter_name FROM Reports r "
                    + "JOIN Users u ON u.id = r.user_id ";

    private final Context context;

    public DatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
        this.context = context;
    }

    // ---------------------------------------------------------------- schema

    @Override
    public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);
        db.setForeignKeyConstraintsEnabled(true);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE Users ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "full_name TEXT NOT NULL, "
                + "email TEXT NOT NULL UNIQUE COLLATE NOCASE, "
                + "phone TEXT NOT NULL UNIQUE, "
                + "password TEXT NOT NULL, "
                + "role TEXT NOT NULL DEFAULT 'citizen' CHECK (role IN ('citizen', 'admin')))");

        db.execSQL("CREATE TABLE Reports ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "user_id INTEGER NOT NULL, "
                + "title TEXT NOT NULL, "
                + "category TEXT NOT NULL CHECK (category IN (" + quoted(ReportCategory.ALL) + ")), "
                + "description TEXT NOT NULL, "
                + "image_path TEXT, "
                + "location_name TEXT, "
                + "latitude REAL CHECK (latitude BETWEEN -90 AND 90), "
                + "longitude REAL CHECK (longitude BETWEEN -180 AND 180), "
                + "status TEXT NOT NULL DEFAULT 'Pending' "
                + "CHECK (status IN (" + quoted(ReportStatus.ALL) + ")), "
                + "created_at INTEGER NOT NULL, "
                + "updated_at INTEGER NOT NULL, "
                + "CHECK (location_name IS NOT NULL "
                + "OR (latitude IS NOT NULL AND longitude IS NOT NULL)), "
                + "FOREIGN KEY (user_id) REFERENCES Users(id) ON DELETE CASCADE)");

        db.execSQL("CREATE TABLE ReportHistory ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "report_id INTEGER NOT NULL, "
                + "old_status TEXT, "
                + "new_status TEXT NOT NULL CHECK (new_status IN (" + quoted(ReportStatus.ALL) + ")), "
                + "admin_response TEXT, "
                + "changed_at INTEGER NOT NULL, "
                + "FOREIGN KEY (report_id) REFERENCES Reports(id) ON DELETE CASCADE)");

        db.execSQL("CREATE TABLE Notifications ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "user_id INTEGER NOT NULL, "
                + "report_id INTEGER NOT NULL, "
                + "message TEXT NOT NULL, "
                + "is_read INTEGER NOT NULL DEFAULT 0 CHECK (is_read IN (0, 1)), "
                + "created_at INTEGER NOT NULL, "
                + "FOREIGN KEY (user_id) REFERENCES Users(id) ON DELETE CASCADE, "
                + "FOREIGN KEY (report_id) REFERENCES Reports(id) ON DELETE CASCADE)");

        db.execSQL("CREATE INDEX idx_reports_user ON Reports(user_id)");
        db.execSQL("CREATE INDEX idx_reports_status ON Reports(status)");
        db.execSQL("CREATE INDEX idx_history_report ON ReportHistory(report_id)");
        db.execSQL("CREATE INDEX idx_notifications_user ON Notifications(user_id)");

        SampleData.insert(context, db);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // Version 1 is the first schema. When DATABASE_VERSION is raised, add ALTER TABLE steps
        // here instead of dropping tables, so that saved reports are kept.
    }

    private static String quoted(List<String> values) {
        return "'" + String.join("', '", values) + "'";
    }

    // ----------------------------------------------------------------- users

    @Nullable
    @Override
    public User login(String emailOrPhone, String password) {
        String identifier = emailOrPhone.trim();
        try (Cursor c = getReadableDatabase().rawQuery(
                "SELECT * FROM Users WHERE email = ? OR phone = ?",
                new String[]{identifier, ValidationUtils.normalizePhone(identifier)})) {
            while (c.moveToNext()) {
                if (PasswordUtils.verify(password, text(c, "password"))) {
                    return readUser(c);
                }
            }
        }
        return null;
    }

    @Override
    public long registerCitizen(String fullName, String email, String phone, String password) {
        return insertUser(getWritableDatabase(), fullName, email, phone, password,
                User.ROLE_CITIZEN);
    }

    static long insertUser(SQLiteDatabase db, String fullName, String email, String phone,
                           String password, String role) {
        ContentValues values = profileValues(fullName, email, phone);
        values.put("password", PasswordUtils.hash(password));
        values.put("role", role);
        return db.insert(TABLE_USERS, null, values);
    }

    private static ContentValues profileValues(String fullName, String email, String phone) {
        ContentValues values = new ContentValues();
        values.put("full_name", fullName.trim());
        values.put("email", email.trim());
        values.put("phone", ValidationUtils.normalizePhone(phone));
        return values;
    }

    @Override
    public boolean isEmailTaken(String email, long exceptUserId) {
        return exists("SELECT 1 FROM Users WHERE email = ? AND id != ?",
                email.trim(), String.valueOf(exceptUserId));
    }

    @Override
    public boolean isPhoneTaken(String phone, long exceptUserId) {
        return exists("SELECT 1 FROM Users WHERE phone = ? AND id != ?",
                ValidationUtils.normalizePhone(phone), String.valueOf(exceptUserId));
    }

    private boolean exists(String sql, String... args) {
        try (Cursor c = getReadableDatabase().rawQuery(sql, args)) {
            return c.moveToFirst();
        }
    }

    @Nullable
    @Override
    public User getUser(long userId) {
        try (Cursor c = getReadableDatabase().rawQuery("SELECT * FROM Users WHERE id = ?",
                new String[]{String.valueOf(userId)})) {
            return c.moveToFirst() ? readUser(c) : null;
        }
    }

    @Override
    public boolean updateProfile(long userId, String fullName, String email, String phone) {
        if (isEmailTaken(email, userId) || isPhoneTaken(phone, userId)) {
            return false;
        }
        return getWritableDatabase().update(TABLE_USERS, profileValues(fullName, email, phone),
                "id = ?", new String[]{String.valueOf(userId)}) == 1;
    }

    @Override
    public boolean changePassword(long userId, String currentPassword, String newPassword) {
        String[] id = {String.valueOf(userId)};
        String storedHash;
        try (Cursor c = getReadableDatabase().rawQuery(
                "SELECT password FROM Users WHERE id = ?", id)) {
            if (!c.moveToFirst()) {
                return false;
            }
            storedHash = c.getString(0);
        }
        if (!PasswordUtils.verify(currentPassword, storedHash)) {
            return false;
        }
        ContentValues values = new ContentValues();
        values.put("password", PasswordUtils.hash(newPassword));
        return getWritableDatabase().update(TABLE_USERS, values, "id = ?", id) == 1;
    }

    // --------------------------------------------------------------- reports

    @Override
    public long submitReport(Report report) {
        long now = System.currentTimeMillis();
        report.setStatus(ReportStatus.PENDING);
        report.setCreatedAt(now);
        report.setUpdatedAt(now);

        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            long id = insertReport(db, report);
            insertHistory(db, id, null, ReportStatus.PENDING, null, now);
            insertNotification(db, report.getUserId(), id,
                    context.getString(R.string.notification_received, report.getTitle()),
                    false, now);
            db.setTransactionSuccessful();
            report.setId(id);
            return id;
        } finally {
            db.endTransaction();
        }
    }

    static long insertReport(SQLiteDatabase db, Report report) {
        ContentValues values = new ContentValues();
        values.put("user_id", report.getUserId());
        values.put("title", report.getTitle());
        values.put("category", report.getCategory());
        values.put("description", report.getDescription());
        values.put("image_path", report.getImagePath());
        values.put("location_name", report.getLocationName());
        values.put("latitude", report.getLatitude());
        values.put("longitude", report.getLongitude());
        values.put("status", report.getStatus());
        values.put("created_at", report.getCreatedAt());
        values.put("updated_at", report.getUpdatedAt());
        return db.insertOrThrow(TABLE_REPORTS, null, values);
    }

    @Nullable
    @Override
    public Report getReport(long reportId) {
        try (Cursor c = getReadableDatabase().rawQuery(REPORT_SELECT + "WHERE r.id = ?",
                new String[]{String.valueOf(reportId)})) {
            return c.moveToFirst() ? readReport(c) : null;
        }
    }

    @Override
    public List<Report> getReports(ReportFilter filter) {
        StringBuilder sql = new StringBuilder(REPORT_SELECT).append("WHERE 1 = 1");
        List<String> args = new ArrayList<>();
        if (filter.userId != null) {
            // A number, so it is safe to place in the statement directly.
            sql.append(" AND r.user_id = ").append(filter.userId.longValue());
        }
        if (filter.status != null) {
            sql.append(" AND r.status = ?");
            args.add(filter.status);
        }
        if (filter.category != null) {
            sql.append(" AND r.category = ?");
            args.add(filter.category);
        }
        if (filter.searchText != null && !filter.searchText.trim().isEmpty()) {
            String escaped = filter.searchText.trim()
                    .replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
            String[] columns = {"r.title", "r.description", "r.category",
                    "IFNULL(r.location_name, '')", "printf('CV-%05d', r.id)"};
            sql.append(" AND (");
            for (int i = 0; i < columns.length; i++) {
                sql.append(i == 0 ? "" : " OR ").append(columns[i]).append(" LIKE ? ESCAPE '\\'");
                args.add("%" + escaped + "%");
            }
            sql.append(")");
        }
        sql.append(" ORDER BY r.created_at DESC, r.id DESC");
        if (filter.limit > 0) {
            sql.append(" LIMIT ").append(filter.limit);
        }

        List<Report> reports = new ArrayList<>();
        try (Cursor c = getReadableDatabase().rawQuery(sql.toString(),
                args.toArray(new String[0]))) {
            while (c.moveToNext()) {
                reports.add(readReport(c));
            }
        }
        return reports;
    }

    @Override
    public Map<String, Integer> countByStatus(@Nullable Long userId) {
        String where = userId == null ? "" : " WHERE user_id = " + userId.longValue();
        return count("status", ReportStatus.ALL, where);
    }

    @Override
    public Map<String, Integer> countByCategory() {
        return count("category", ReportCategory.ALL, "");
    }

    private Map<String, Integer> count(String column, List<String> keys, String where) {
        Map<String, Integer> counts = new LinkedHashMap<>();
        for (String key : keys) {
            counts.put(key, 0);
        }
        try (Cursor c = getReadableDatabase().rawQuery("SELECT " + column + ", COUNT(*) FROM Reports"
                + where + " GROUP BY " + column, null)) {
            while (c.moveToNext()) {
                counts.put(c.getString(0), c.getInt(1));
            }
        }
        return counts;
    }

    @Override
    public boolean updateReport(long reportId, String newStatus, @Nullable String adminResponse) {
        String response = adminResponse == null || adminResponse.trim().isEmpty()
                ? null : adminResponse.trim();
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            Report report = getReport(reportId);
            if (report == null) {
                return false;
            }
            String oldStatus = report.getStatus();
            boolean statusChanged = !oldStatus.equals(newStatus);
            if (!statusChanged && response == null) {
                return false;
            }
            long now = System.currentTimeMillis();
            ContentValues values = new ContentValues();
            values.put("status", newStatus);
            values.put("updated_at", now);
            db.update(TABLE_REPORTS, values, "id = ?", new String[]{String.valueOf(reportId)});
            insertHistory(db, reportId, oldStatus, newStatus, response, now);
            int message = statusChanged
                    ? messageForStatus(newStatus) : R.string.notification_response;
            insertNotification(db, report.getUserId(), reportId,
                    context.getString(message, report.getTitle()), false, now);
            db.setTransactionSuccessful();
            return true;
        } finally {
            db.endTransaction();
        }
    }

    static int messageForStatus(String status) {
        switch (status) {
            case ReportStatus.UNDER_REVIEW:
                return R.string.notification_under_review;
            case ReportStatus.IN_PROGRESS:
                return R.string.notification_in_progress;
            case ReportStatus.RESOLVED:
                return R.string.notification_resolved;
            case ReportStatus.REJECTED:
                return R.string.notification_rejected;
            default:
                return R.string.notification_pending;
        }
    }

    // --------------------------------------------------------------- history

    static void insertHistory(SQLiteDatabase db, long reportId, @Nullable String oldStatus,
                              String newStatus, @Nullable String response, long changedAt) {
        ContentValues values = new ContentValues();
        values.put("report_id", reportId);
        values.put("old_status", oldStatus);
        values.put("new_status", newStatus);
        values.put("admin_response", response);
        values.put("changed_at", changedAt);
        db.insertOrThrow(TABLE_HISTORY, null, values);
    }

    @Override
    public List<ReportHistory> getHistory(long reportId) {
        List<ReportHistory> history = new ArrayList<>();
        try (Cursor c = getReadableDatabase().rawQuery(
                "SELECT * FROM ReportHistory WHERE report_id = ? ORDER BY changed_at DESC, id DESC",
                new String[]{String.valueOf(reportId)})) {
            while (c.moveToNext()) {
                history.add(new ReportHistory(number(c, "id"), number(c, "report_id"),
                        text(c, "old_status"), text(c, "new_status"),
                        text(c, "admin_response"), number(c, "changed_at")));
            }
        }
        return history;
    }

    // --------------------------------------------------------- notifications

    static void insertNotification(SQLiteDatabase db, long userId, long reportId, String message,
                                   boolean read, long createdAt) {
        ContentValues values = new ContentValues();
        values.put("user_id", userId);
        values.put("report_id", reportId);
        values.put("message", message);
        values.put("is_read", read ? 1 : 0);
        values.put("created_at", createdAt);
        db.insertOrThrow(TABLE_NOTIFICATIONS, null, values);
    }

    @Override
    public List<Notification> getNotifications(long userId) {
        List<Notification> notifications = new ArrayList<>();
        try (Cursor c = getReadableDatabase().rawQuery(
                "SELECT * FROM Notifications WHERE user_id = ? ORDER BY created_at DESC, id DESC",
                new String[]{String.valueOf(userId)})) {
            while (c.moveToNext()) {
                notifications.add(new Notification(number(c, "id"), number(c, "user_id"),
                        number(c, "report_id"), text(c, "message"),
                        number(c, "is_read") == 1, number(c, "created_at")));
            }
        }
        return notifications;
    }

    @Override
    public int countUnreadNotifications(long userId) {
        try (Cursor c = getReadableDatabase().rawQuery(
                "SELECT COUNT(*) FROM Notifications WHERE user_id = ? AND is_read = 0",
                new String[]{String.valueOf(userId)})) {
            c.moveToFirst();
            return c.getInt(0);
        }
    }

    @Override
    public void markNotificationRead(long notificationId) {
        markRead("id = ?", notificationId);
    }

    @Override
    public void markAllNotificationsRead(long userId) {
        markRead("user_id = ?", userId);
    }

    private void markRead(String where, long id) {
        ContentValues values = new ContentValues();
        values.put("is_read", 1);
        getWritableDatabase().update(TABLE_NOTIFICATIONS, values, where,
                new String[]{String.valueOf(id)});
    }

    // -------------------------------------------------------- cursor reading

    private static User readUser(Cursor c) {
        return new User(number(c, "id"), text(c, "full_name"), text(c, "email"),
                text(c, "phone"), text(c, "role"));
    }

    private static Report readReport(Cursor c) {
        Report report = new Report();
        report.setId(number(c, "id"));
        report.setUserId(number(c, "user_id"));
        report.setTitle(text(c, "title"));
        report.setCategory(text(c, "category"));
        report.setDescription(text(c, "description"));
        report.setImagePath(text(c, "image_path"));
        report.setLocationName(text(c, "location_name"));
        report.setCoordinates(decimal(c, "latitude"), decimal(c, "longitude"));
        report.setStatus(text(c, "status"));
        report.setCreatedAt(number(c, "created_at"));
        report.setUpdatedAt(number(c, "updated_at"));
        report.setReporterName(text(c, "reporter_name"));
        return report;
    }

    private static long number(Cursor c, String column) {
        return c.getLong(c.getColumnIndexOrThrow(column));
    }

    @Nullable
    private static String text(Cursor c, String column) {
        return c.getString(c.getColumnIndexOrThrow(column));
    }

    @Nullable
    private static Double decimal(Cursor c, String column) {
        int index = c.getColumnIndexOrThrow(column);
        return c.isNull(index) ? null : c.getDouble(index);
    }
}
