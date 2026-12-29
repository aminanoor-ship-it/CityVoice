package com.cityvoice.app;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import android.database.Cursor;
import android.database.sqlite.SQLiteConstraintException;

import androidx.test.core.app.ApplicationProvider;

import com.cityvoice.app.database.DatabaseHelper;
import com.cityvoice.app.models.Report;
import com.cityvoice.app.models.ReportCategory;
import com.cityvoice.app.models.ReportFilter;
import com.cityvoice.app.models.ReportHistory;
import com.cityvoice.app.models.ReportStatus;
import com.cityvoice.app.models.User;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;

import java.util.List;

@RunWith(RobolectricTestRunner.class)
public class DatabaseWorkflowTest {
    private DatabaseHelper db;

    @Before
    public void open() {
        db = new DatabaseHelper(ApplicationProvider.getApplicationContext());
    }

    @After
    public void close() {
        db.close();
    }

    private long register(String email, String phone) {
        return db.registerCitizen("Test Person", email, phone, "Secret123");
    }

    private Report newReport(long userId, String title) {
        Report report = new Report();
        report.setUserId(userId);
        report.setTitle(title);
        report.setCategory(ReportCategory.WATER);
        report.setDescription("A long enough description");
        report.setLocationName("Main Street");
        return report;
    }

    @Test
    public void registrationAndLogin() {
        long id = register("Test@Example.com", "+1 (555) 010-0100");
        assertTrue(id > 0);
        assertEquals(id, db.login("test@example.COM", "Secret123").getId());
        assertEquals(id, db.login("+1 555 010 0100", "Secret123").getId());
        assertNull(db.login("test@example.com", "secret123"));
        assertNull(db.login("nobody@example.com", "Secret123"));
        assertTrue(db.isEmailTaken("TEST@example.com", -1));
        assertFalse(db.isEmailTaken("test@example.com", id));
        assertEquals(-1, register("test@example.com", "5550100199"));
        try (Cursor c = db.getReadableDatabase().rawQuery(
                "SELECT password FROM Users WHERE id = " + id, null)) {
            assertTrue(c.moveToFirst());
            assertFalse(c.getString(0).contains("Secret123"));
        }
    }

    @Test
    public void demoAccountsHaveTheirRoles() {
        User admin = db.login("admin@cityvoice.local", "Admin@123");
        assertNotNull(admin);
        assertTrue(admin.isAdmin());
        assertFalse(db.login("citizen@cityvoice.local", "Citizen@123").isAdmin());
        assertEquals(6, db.getReports(new ReportFilter()).size());
    }

    @Test
    public void statusChangeReachesHistoryAndNotifications() {
        long user = register("a@example.com", "5550100200");
        long id = db.submitReport(newReport(user, "Leaking pipe"));
        assertEquals(1, db.getHistory(id).size());
        assertEquals(1, db.countUnreadNotifications(user));

        assertFalse(db.updateReport(id, ReportStatus.PENDING, "  "));
        assertTrue(db.updateReport(id, ReportStatus.IN_PROGRESS, "Team on the way"));
        assertTrue(db.updateReport(id, ReportStatus.IN_PROGRESS, "Almost done"));
        assertTrue(db.updateReport(id, ReportStatus.RESOLVED, null));

        assertEquals(ReportStatus.RESOLVED, db.getReport(id).getStatus());
        List<ReportHistory> history = db.getHistory(id);
        assertEquals(4, history.size());
        assertEquals(ReportStatus.IN_PROGRESS, history.get(0).getOldStatus());
        assertEquals(ReportStatus.RESOLVED, history.get(0).getNewStatus());
        assertEquals("Team on the way", history.get(2).getAdminResponse());
        assertEquals(4, db.getNotifications(user).size());
        assertTrue(db.getNotifications(user).get(0).getMessage().contains("resolved"));

        db.markNotificationRead(db.getNotifications(user).get(0).getId());
        assertEquals(3, db.countUnreadNotifications(user));
        db.markAllNotificationsRead(user);
        assertEquals(0, db.countUnreadNotifications(user));
    }

    @Test
    public void searchAndFilters() {
        long user = register("b@example.com", "5550100300");
        long id = db.submitReport(newReport(user, "100% flooded"));
        db.submitReport(newReport(user, "Quiet street"));

        ReportFilter mine = new ReportFilter();
        mine.userId = user;
        assertEquals(2, db.getReports(mine).size());
        mine.searchText = "0% f";
        assertEquals(1, db.getReports(mine).size());
        mine.searchText = "%";
        assertEquals(1, db.getReports(mine).size());
        mine.searchText = db.getReport(id).getReportNumber();
        assertEquals(1, db.getReports(mine).size());
        mine.searchText = null;
        mine.status = ReportStatus.RESOLVED;
        assertEquals(0, db.getReports(mine).size());

        ReportFilter all = new ReportFilter();
        all.category = ReportCategory.WATER;
        assertEquals(3, db.getReports(all).size());
        assertEquals(3, (int) db.countByCategory().get(ReportCategory.WATER));
        assertEquals(2, (int) db.countByStatus(user).get(ReportStatus.PENDING));
    }

    @Test
    public void constraintsAreEnforced() {
        assertThrows(SQLiteConstraintException.class,
                () -> db.submitReport(newReport(9999, "No such user")));
        long user = register("c@example.com", "5550100400");
        long id = db.submitReport(newReport(user, "Valid report"));
        assertThrows(SQLiteConstraintException.class,
                () -> db.updateReport(id, "Unknown", null));
        assertEquals(ReportStatus.PENDING, db.getReport(id).getStatus());
        assertEquals(1, db.getHistory(id).size());
    }

    @Test
    public void profileAndPassword() {
        long user = register("d@example.com", "5550100500");
        assertFalse(db.updateProfile(user, "New Name", "admin@cityvoice.local", "5550100500"));
        assertTrue(db.updateProfile(user, "New Name", "e@example.com", "5550100501"));
        assertEquals("New", db.getUser(user).getFirstName());
        assertFalse(db.changePassword(user, "wrong", "Another123"));
        assertTrue(db.changePassword(user, "Secret123", "Another123"));
        assertNull(db.login("e@example.com", "Secret123"));
        assertNotNull(db.login("e@example.com", "Another123"));
        assertNotEquals(user, db.login("admin@cityvoice.local", "Admin@123").getId());
    }
}
