package com.cityvoice.app;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.robolectric.Shadows.shadowOf;

import android.Manifest;
import android.app.Activity;
import android.app.Application;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.location.Location;
import android.location.LocationManager;
import android.net.Uri;
import android.os.Looper;
import android.os.SystemClock;
import android.provider.MediaStore;
import android.view.View;
import android.widget.TextView;

import androidx.recyclerview.widget.RecyclerView;
import androidx.test.core.app.ApplicationProvider;

import com.cityvoice.app.activities.AdminDashboardActivity;
import com.cityvoice.app.activities.AdminReportDetailsActivity;
import com.cityvoice.app.activities.AdminReportsActivity;
import com.cityvoice.app.activities.EditProfileActivity;
import com.cityvoice.app.activities.HomeActivity;
import com.cityvoice.app.activities.LoginActivity;
import com.cityvoice.app.activities.MyReportsActivity;
import com.cityvoice.app.activities.NotificationsActivity;
import com.cityvoice.app.activities.ProfileActivity;
import com.cityvoice.app.activities.RegisterActivity;
import com.cityvoice.app.activities.ReportDetailsActivity;
import com.cityvoice.app.activities.ReportProblemActivity;
import com.cityvoice.app.activities.SplashActivity;
import com.cityvoice.app.database.CityVoiceRepository;
import com.cityvoice.app.database.DatabaseHelper;
import com.cityvoice.app.database.RepositoryProvider;
import com.cityvoice.app.models.Report;
import com.cityvoice.app.models.ReportFilter;
import com.cityvoice.app.models.ReportStatus;
import com.cityvoice.app.utils.SessionManager;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.util.ReflectionHelpers;

import java.io.File;
import java.io.FileOutputStream;
import java.util.function.BooleanSupplier;

/** Opens the real screens and presses their buttons. */
@RunWith(RobolectricTestRunner.class)
public class ScreenWorkflowTest {
    private CityVoiceRepository repository;
    private SessionManager session;

    @Before
    public void setUp() {
        ReflectionHelpers.setStaticField(RepositoryProvider.class, "instance", null);
        repository = RepositoryProvider.get(ApplicationProvider.getApplicationContext());
        session = new SessionManager(ApplicationProvider.getApplicationContext());
    }

    @After
    public void tearDown() {
        ((DatabaseHelper) repository).close();
    }

    private void logIn(String email, String password) {
        session.logIn(repository.login(email, password).getId());
    }

    private void logInCitizen() {
        logIn("citizen@cityvoice.local", "Citizen@123");
    }

    private void logInAdmin() {
        logIn("admin@cityvoice.local", "Admin@123");
    }

    private <T extends Activity> T open(Class<T> type) {
        return open(type, new Intent());
    }

    private <T extends Activity> T open(Class<T> type, Intent intent) {
        ActivityController<T> controller = Robolectric.buildActivity(type, intent).setup();
        settle();
        return controller.get();
    }

    private void settle() {
        try {
            for (int i = 0; i < 5; i++) {
                shadowOf(Looper.getMainLooper()).idle();
                Thread.sleep(40);
            }
        } catch (InterruptedException e) {
            throw new AssertionError(e);
        }
        shadowOf(Looper.getMainLooper()).idle();
    }

    private void waitFor(BooleanSupplier condition) {
        long end = System.currentTimeMillis() + 20_000;
        while (!condition.getAsBoolean()) {
            assertTrue("Timed out", System.currentTimeMillis() < end);
            settle();
        }
    }

    private static void type(Activity activity, int id, String text) {
        ((TextView) activity.findViewById(id)).setText(text);
    }

    private static String nextScreen(Activity activity) {
        Intent next = shadowOf(activity).getNextStartedActivity();
        return next == null ? null : next.getComponent().getShortClassName();
    }

    /** Writes a PNG of the screen when the build passes -Pscreenshots=folder. */
    private void screenshot(Activity activity, String name) throws Exception {
        String folder = System.getProperty("screenshots");
        if (folder == null) {
            return;
        }
        View view = activity.getWindow().getDecorView();
        Bitmap bitmap = Bitmap.createBitmap(view.getWidth(), view.getHeight(),
                Bitmap.Config.ARGB_8888);
        view.draw(new Canvas(bitmap));
        try (FileOutputStream out = new FileOutputStream(new File(folder, name + ".png"))) {
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out);
        }
    }

    @Test
    public void splashOpensLoginThenHome() throws Exception {
        SplashActivity splash = open(SplashActivity.class);
        screenshot(splash, "01_splash");
        waitFor(() -> {
            shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(2));
            return splash.isFinishing();
        });
        assertEquals(".activities.LoginActivity", nextScreen(splash));
    }

    @Test
    public void loginRoutesByRole() throws Exception {
        LoginActivity login = open(LoginActivity.class);
        screenshot(login, "02_login");
        login.findViewById(R.id.login_button).performClick();
        assertNull(nextScreen(login));

        type(login, R.id.identifier_input, "citizen@cityvoice.local");
        type(login, R.id.password_input, "wrong password");
        login.findViewById(R.id.login_button).performClick();
        waitFor(() -> login.findViewById(R.id.login_button).isEnabled());
        assertEquals(-1, session.getUserId());

        type(login, R.id.password_input, "Citizen@123");
        login.findViewById(R.id.login_button).performClick();
        waitFor(login::isFinishing);
        assertEquals(".activities.HomeActivity", nextScreen(login));

        LoginActivity admin = open(LoginActivity.class);
        type(admin, R.id.identifier_input, "0500000001");
        type(admin, R.id.password_input, "Admin@123");
        admin.findViewById(R.id.login_button).performClick();
        waitFor(admin::isFinishing);
        assertEquals(".activities.AdminDashboardActivity", nextScreen(admin));
    }

    @Test
    public void registrationCreatesAccount() throws Exception {
        RegisterActivity register = open(RegisterActivity.class);
        type(register, R.id.name_input, "New Person");
        type(register, R.id.email_input, "not an email");
        type(register, R.id.phone_input, "12");
        type(register, R.id.password_input, "short");
        type(register, R.id.confirm_input, "different");
        register.findViewById(R.id.register_button).performClick();
        settle();
        screenshot(register, "03_register_errors");
        assertEquals(-1, session.getUserId());

        type(register, R.id.email_input, "new@example.com");
        type(register, R.id.phone_input, "5550100700");
        type(register, R.id.password_input, "Secret123");
        type(register, R.id.confirm_input, "Secret123");
        register.findViewById(R.id.register_button).performClick();
        waitFor(register::isFinishing);
        assertNotNull(repository.login("new@example.com", "Secret123"));
        assertEquals(".activities.HomeActivity", nextScreen(register));
    }

    @Test
    public void citizenScreensAndNavigation() throws Exception {
        logInCitizen();
        HomeActivity home = open(HomeActivity.class);
        screenshot(home, "04_home");
        assertEquals("4", ((TextView) home.findViewById(R.id.stat_total)
                .findViewById(R.id.stat_value)).getText().toString());
        assertEquals(5, ((RecyclerView) home.findViewById(R.id.recent_list))
                .getAdapter().getItemCount());
        int[] tabs = {R.id.nav_report, R.id.nav_my_reports, R.id.nav_notifications,
                R.id.nav_profile};
        String[] screens = {"ReportProblemActivity", "MyReportsActivity",
                "NotificationsActivity", "ProfileActivity"};
        for (int i = 0; i < tabs.length; i++) {
            home.findViewById(tabs[i]).performClick();
            assertEquals(".activities." + screens[i], nextScreen(home));
        }

        MyReportsActivity mine = open(MyReportsActivity.class);
        screenshot(mine, "06_my_reports");
        RecyclerView list = mine.findViewById(R.id.report_list);
        assertEquals(4, list.getAdapter().getItemCount());
        mine.findViewById(R.id.chip_resolved).performClick();
        settle();
        assertEquals(1, list.getAdapter().getItemCount());
        mine.findViewById(R.id.chip_all).performClick();
        type(mine, R.id.search_input, "pothole");
        settle();
        assertEquals(1, list.getAdapter().getItemCount());

        NotificationsActivity alerts = open(NotificationsActivity.class);
        screenshot(alerts, "08_notifications");
        alerts.findViewById(R.id.action_mark_all_read).performClick();
        assertEquals(0, repository.countUnreadNotifications(session.getUserId()));

        ProfileActivity profile = open(ProfileActivity.class);
        screenshot(profile, "09_profile");
        profile.findViewById(R.id.edit_button).performClick();
        assertEquals(".activities.EditProfileActivity", nextScreen(profile));

        EditProfileActivity edit = open(EditProfileActivity.class);
        screenshot(edit, "10_edit_profile");
        type(edit, R.id.name_input, "Changed Name");
        edit.findViewById(R.id.save_button).performClick();
        waitFor(edit::isFinishing);
        assertEquals("Changed Name", repository.getUser(session.getUserId()).getFullName());
    }

    @Test
    public void reportFormValidatesAndSubmits() throws Exception {
        logInCitizen();
        ReportProblemActivity form = open(ReportProblemActivity.class);
        form.findViewById(R.id.submit_button).performClick();
        assertNull(nextScreen(form));

        type(form, R.id.title_input, "Broken water pipe");
        type(form, R.id.category_input, "Water Problems");
        type(form, R.id.description_input, "Water runs across the road all day.");
        type(form, R.id.address_input, "Hill Road 5");
        settle();
        screenshot(form, "05_report_problem");
        form.findViewById(R.id.submit_button).performClick();
        assertEquals(".activities.ReportDetailsActivity", nextScreen(form));

        ReportFilter filter = new ReportFilter();
        filter.userId = session.getUserId();
        filter.searchText = "Broken water pipe";
        Report saved = repository.getReports(filter).get(0);
        assertEquals("Hill Road 5", saved.getLocationName());
        assertEquals(ReportStatus.PENDING, saved.getStatus());
        assertEquals("", ((TextView) form.findViewById(R.id.title_input)).getText().toString());
    }

    @Test
    public void citizenCannotOpenOthersOrAdminScreens() throws Exception {
        logInCitizen();
        ReportFilter all = new ReportFilter();
        for (Report report : repository.getReports(all)) {
            boolean own = report.getUserId() == session.getUserId();
            ReportDetailsActivity details = open(ReportDetailsActivity.class, new Intent()
                    .putExtra(ReportDetailsActivity.EXTRA_REPORT_ID, report.getId()));
            assertEquals(!own, details.isFinishing());
            if (report.getTitle().contains("pothole")) {
                screenshot(details, "07_report_details");
            }
        }
        assertTrue(Robolectric.buildActivity(AdminDashboardActivity.class).create().get()
                .isFinishing());
    }

    @Test
    public void adminUpdatesReport() throws Exception {
        logInAdmin();
        AdminDashboardActivity dashboard = open(AdminDashboardActivity.class);
        screenshot(dashboard, "11_admin_dashboard");
        AdminReportsActivity reports = open(AdminReportsActivity.class);
        screenshot(reports, "12_admin_reports");
        assertEquals(6, ((RecyclerView) reports.findViewById(R.id.report_list))
                .getAdapter().getItemCount());

        AdminReportsActivity pending = open(AdminReportsActivity.class, new Intent()
                .putExtra(AdminReportsActivity.EXTRA_STATUS, ReportStatus.PENDING));
        assertEquals(2, ((RecyclerView) pending.findViewById(R.id.report_list))
                .getAdapter().getItemCount());

        ReportFilter filter = new ReportFilter();
        filter.searchText = "Streetlight out";
        Report report = repository.getReports(filter).get(0);
        AdminReportDetailsActivity details = open(AdminReportDetailsActivity.class, new Intent()
                .putExtra(ReportDetailsActivity.EXTRA_REPORT_ID, report.getId()));
        assertFalse(details.isFinishing());
        type(details, R.id.status_input, ReportStatus.IN_PROGRESS);
        type(details, R.id.response_input, "A technician will visit tonight.");
        details.findViewById(R.id.save_update_button).performClick();
        settle();
        View scroll = details.findViewById(R.id.scroll);
        scroll.scrollTo(0, 1500);
        settle();
        screenshot(details, "13_admin_report_details");
        assertEquals(ReportStatus.IN_PROGRESS, repository.getReport(report.getId()).getStatus());
        assertEquals("A technician will visit tonight.",
                repository.getHistory(report.getId()).get(0).getAdminResponse());
    }

    @Test
    public void galleryPhotoIsCopiedAndSavedWithReport() throws Exception {
        logInCitizen();
        ReportProblemActivity form = open(ReportProblemActivity.class);
        File source = new File(form.getCacheDir(), "gallery.jpg");
        Bitmap large = Bitmap.createBitmap(3000, 2000, Bitmap.Config.ARGB_8888);
        try (FileOutputStream out = new FileOutputStream(source)) {
            large.compress(Bitmap.CompressFormat.JPEG, 80, out);
        }
        form.findViewById(R.id.gallery_button).performClick();
        Intent request = shadowOf(form).getNextStartedActivity();
        assertNotNull(request);
        shadowOf(form).receiveResult(request, Activity.RESULT_OK,
                new Intent().setData(Uri.fromFile(source)));
        waitFor(() -> form.findViewById(R.id.photo_preview).getVisibility() == View.VISIBLE);

        type(form, R.id.title_input, "Photo report");
        type(form, R.id.category_input, "Other");
        type(form, R.id.description_input, "A report that has a photo.");
        type(form, R.id.address_input, "Hill Road 6");
        form.findViewById(R.id.submit_button).performClick();
        ReportFilter filter = new ReportFilter();
        filter.searchText = "Photo report";
        String path = repository.getReports(filter).get(0).getImagePath();
        assertNotNull(path);
        assertFalse(path.equals(source.getAbsolutePath()));
        BitmapFactory.Options size = new BitmapFactory.Options();
        size.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(path, size);
        assertEquals(1600, size.outWidth);
    }

    @Test
    public void cameraAsksForPermissionThenOpens() {
        logInCitizen();
        ReportProblemActivity form = open(ReportProblemActivity.class);
        form.findViewById(R.id.camera_button).performClick();
        assertEquals(Manifest.permission.CAMERA,
                shadowOf(form).getLastRequestedPermission().requestedPermissions[0]);

        shadowOf((Application) ApplicationProvider.getApplicationContext())
                .grantPermissions(Manifest.permission.CAMERA);
        ReportProblemActivity allowed = open(ReportProblemActivity.class);
        allowed.findViewById(R.id.camera_button).performClick();
        assertEquals(MediaStore.ACTION_IMAGE_CAPTURE,
                shadowOf(allowed).getNextStartedActivity().getAction());
    }

    @Test
    public void gpsFillsInCoordinates() {
        logInCitizen();
        shadowOf((Application) ApplicationProvider.getApplicationContext()).grantPermissions(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION);
        LocationManager manager = ApplicationProvider.getApplicationContext()
                .getSystemService(LocationManager.class);
        shadowOf(manager).setLocationEnabled(true);
        shadowOf(manager).setProviderEnabled(LocationManager.GPS_PROVIDER, true);

        ReportProblemActivity form = open(ReportProblemActivity.class);
        form.findViewById(R.id.gps_button).performClick();
        Location location = new Location(LocationManager.GPS_PROVIDER);
        location.setLatitude(12.5);
        location.setLongitude(45.25);
        location.setTime(System.currentTimeMillis());
        location.setElapsedRealtimeNanos(SystemClock.elapsedRealtimeNanos());
        shadowOf(manager).simulateLocation(location);
        TextView coordinates = form.findViewById(R.id.coordinates_text);
        waitFor(() -> coordinates.getVisibility() == View.VISIBLE);
        assertTrue(coordinates.getText().toString().contains("12.5"));
        assertTrue(coordinates.getText().toString().contains("45.25"));
    }
}
