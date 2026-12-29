package com.cityvoice.app.database;

import androidx.annotation.Nullable;

import com.cityvoice.app.models.Notification;
import com.cityvoice.app.models.Report;
import com.cityvoice.app.models.ReportFilter;
import com.cityvoice.app.models.ReportHistory;
import com.cityvoice.app.models.User;

import java.util.List;
import java.util.Map;

/**
 * Everything the screens need from the data layer. Activities use only this interface, so a
 * server-backed implementation can replace {@link DatabaseHelper} in {@link RepositoryProvider}.
 * The methods are synchronous: a network implementation must be called off the main thread.
 */
public interface CityVoiceRepository {

    /** Returns the user when the email or phone and the password match, otherwise null. */
    @Nullable User login(String emailOrPhone, String password);

    /** Creates a citizen account and returns its id, or -1 when it could not be saved. */
    long registerCitizen(String fullName, String email, String phone, String password);

    boolean isEmailTaken(String email, long exceptUserId);

    boolean isPhoneTaken(String phone, long exceptUserId);

    @Nullable User getUser(long userId);

    boolean updateProfile(long userId, String fullName, String email, String phone);

    /** Returns false when the current password is wrong. */
    boolean changePassword(long userId, String currentPassword, String newPassword);

    /** Saves the report, its first history entry and a "received" notification. */
    long submitReport(Report report);

    @Nullable Report getReport(long reportId);

    List<Report> getReports(ReportFilter filter);

    /** Report counts keyed by status, with zero for unused ones. Null counts every user. */
    Map<String, Integer> countByStatus(@Nullable Long userId);

    /** Report counts of all users keyed by category, with zero for unused ones. */
    Map<String, Integer> countByCategory();

    /**
     * Changes the status and/or adds an administrative response, and records it in the history
     * and as a notification. Returns false when the report is missing or nothing would change.
     */
    boolean updateReport(long reportId, String newStatus, @Nullable String adminResponse);

    List<ReportHistory> getHistory(long reportId);

    List<Notification> getNotifications(long userId);

    int countUnreadNotifications(long userId);

    void markNotificationRead(long notificationId);

    void markAllNotificationsRead(long userId);
}
