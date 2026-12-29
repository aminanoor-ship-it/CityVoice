package com.cityvoice.app.activities;

import android.Manifest;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Location;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.util.Log;
import android.view.View;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.core.content.ContextCompat;

import com.cityvoice.app.R;
import com.cityvoice.app.adapters.DropdownAdapter;
import com.cityvoice.app.databinding.ActivityReportProblemBinding;
import com.cityvoice.app.models.Report;
import com.cityvoice.app.models.ReportCategory;
import com.cityvoice.app.utils.AppExecutors;
import com.cityvoice.app.utils.ImageUtils;
import com.cityvoice.app.utils.LocationHelper;

import java.io.File;
import java.io.IOException;

/** The form for a new report, with photo and location. */
public class ReportProblemActivity extends CitizenNavActivity {
    private static final String TAG = "ReportProblem";
    private static final String STATE_PHOTO = "photo";
    private static final String STATE_CAMERA_FILE = "camera_file";
    private static final String STATE_LATITUDE = "latitude";
    private static final String STATE_LONGITUDE = "longitude";

    private ActivityReportProblemBinding views;
    private LocationHelper locationHelper;
    @Nullable private String photoPath;
    @Nullable private String cameraFilePath;
    @Nullable private Double latitude;
    @Nullable private Double longitude;

    private final ActivityResultLauncher<PickVisualMediaRequest> galleryLauncher =
            registerForActivityResult(new ActivityResultContracts.PickVisualMedia(), uri -> {
                if (uri != null) {
                    addPhoto(uri, null);
                }
            });

    private final ActivityResultLauncher<Uri> cameraLauncher =
            registerForActivityResult(new ActivityResultContracts.TakePicture(), taken -> {
                String path = cameraFilePath;
                cameraFilePath = null;
                if (path == null) {
                    return;
                }
                File file = new File(path);
                if (taken || file.length() > 0) {
                    addPhoto(Uri.fromFile(file), path);
                } else {
                    ImageUtils.delete(path);
                }
            });

    private final ActivityResultLauncher<String> cameraPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted) {
                    openCamera();
                } else {
                    showPermissionMessage(R.string.camera_permission,
                            Manifest.permission.CAMERA);
                }
            });

    private final ActivityResultLauncher<String[]> locationPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(),
                    result -> {
                        if (locationHelper.hasPermission()) {
                            findLocation();
                        } else {
                            showPermissionMessage(R.string.location_permission,
                                    Manifest.permission.ACCESS_FINE_LOCATION);
                        }
                    });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!hasAccess()) {
            return;
        }
        views = ActivityReportProblemBinding.inflate(getLayoutInflater());
        setContentView(views.getRoot());
        setUpBottomNav(views.bottomNav, R.id.nav_report);
        locationHelper = new LocationHelper(this);

        views.categoryInput.setAdapter(new DropdownAdapter(this, ReportCategory.ALL));
        views.galleryButton.setOnClickListener(v -> galleryLauncher.launch(
                new PickVisualMediaRequest.Builder()
                        .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                        .build()));
        views.cameraButton.setOnClickListener(v -> onCameraClick());
        views.removePhotoButton.setOnClickListener(v -> removePhoto());
        views.gpsButton.setOnClickListener(v -> onGpsClick());
        views.removeGpsButton.setOnClickListener(v -> setCoordinates(null, null));
        views.submitButton.setOnClickListener(v -> submit());

        if (savedInstanceState != null) {
            photoPath = savedInstanceState.getString(STATE_PHOTO);
            cameraFilePath = savedInstanceState.getString(STATE_CAMERA_FILE);
            if (savedInstanceState.containsKey(STATE_LATITUDE)) {
                latitude = savedInstanceState.getDouble(STATE_LATITUDE);
                longitude = savedInstanceState.getDouble(STATE_LONGITUDE);
            }
        }
        showPhoto();
        setCoordinates(latitude, longitude);
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle state) {
        super.onSaveInstanceState(state);
        state.putString(STATE_PHOTO, photoPath);
        state.putString(STATE_CAMERA_FILE, cameraFilePath);
        if (latitude != null && longitude != null) {
            state.putDouble(STATE_LATITUDE, latitude);
            state.putDouble(STATE_LONGITUDE, longitude);
        }
    }

    @Override
    protected void refresh() {
        // The form keeps what the user has typed; there is nothing to reload.
    }

    // ----------------------------------------------------------------- photo

    private void onCameraClick() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                == PackageManager.PERMISSION_GRANTED) {
            openCamera();
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA);
        }
    }

    private void openCamera() {
        try {
            File file = ImageUtils.createCameraFile(this);
            cameraFilePath = file.getAbsolutePath();
            cameraLauncher.launch(ImageUtils.uriForCameraFile(this, file));
        } catch (ActivityNotFoundException e) {
            ImageUtils.delete(cameraFilePath);
            cameraFilePath = null;
            showMessage(R.string.error_no_camera);
        } catch (IOException e) {
            Log.w(TAG, "Could not create a camera file", e);
            showMessage(R.string.error_photo);
        }
    }

    /** Copies the photo into app storage. temporaryFile is the camera file to clean up, if any. */
    private void addPhoto(Uri uri, @Nullable String temporaryFile) {
        setPhotoBusy(true);
        AppExecutors.background(() -> {
            String saved = null;
            try {
                saved = ImageUtils.savePhoto(getApplicationContext(), uri);
            } catch (IOException | SecurityException e) {
                Log.w(TAG, "Could not save the photo", e);
            }
            if (temporaryFile != null) {
                ImageUtils.delete(temporaryFile);
            }
            String path = saved;
            AppExecutors.main(() -> {
                if (isGone()) {
                    ImageUtils.delete(path);
                    return;
                }
                setPhotoBusy(false);
                if (path == null) {
                    showMessage(R.string.error_photo);
                    return;
                }
                ImageUtils.delete(photoPath);
                photoPath = path;
                showPhoto();
                showMessage(R.string.photo_added);
            });
        });
    }

    private void setPhotoBusy(boolean busy) {
        views.photoStatus.setVisibility(busy ? View.VISIBLE : View.GONE);
        views.galleryButton.setEnabled(!busy);
        views.cameraButton.setEnabled(!busy);
        views.removePhotoButton.setEnabled(!busy);
        views.submitButton.setEnabled(!busy);
    }

    private void removePhoto() {
        ImageUtils.delete(photoPath);
        photoPath = null;
        showPhoto();
    }

    private void showPhoto() {
        int visibility = photoPath == null ? View.GONE : View.VISIBLE;
        views.photoPreview.setVisibility(visibility);
        views.removePhotoButton.setVisibility(visibility);
        ImageUtils.load(views.photoPreview, photoPath, 1000, R.drawable.ic_gallery);
    }

    // -------------------------------------------------------------- location

    private void onGpsClick() {
        if (locationHelper.hasPermission()) {
            findLocation();
        } else {
            locationPermissionLauncher.launch(LocationHelper.PERMISSIONS);
        }
    }

    private void findLocation() {
        if (!locationHelper.isLocationEnabled()) {
            messageBar(R.string.location_disabled)
                    .setAction(R.string.settings, v -> openSettings(
                            new Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)))
                    .show();
            return;
        }
        setLocationBusy(true);
        locationHelper.requestCurrentLocation(new LocationHelper.Callback() {
            @Override
            public void onLocation(@NonNull Location location, @Nullable String address) {
                if (isGone()) {
                    return;
                }
                setLocationBusy(false);
                setCoordinates(location.getLatitude(), location.getLongitude());
                if (address != null && textOf(views.addressInput).trim().isEmpty()) {
                    views.addressInput.setText(address);
                }
                views.addressLayout.setError(null);
            }

            @Override
            public void onUnavailable() {
                if (!isGone()) {
                    setLocationBusy(false);
                    showMessage(R.string.location_unavailable);
                }
            }
        });
    }

    private void setLocationBusy(boolean busy) {
        views.gpsButton.setEnabled(!busy);
        views.gpsButton.setText(busy ? R.string.finding_location : R.string.use_gps);
    }

    private void setCoordinates(@Nullable Double newLatitude, @Nullable Double newLongitude) {
        latitude = newLatitude;
        longitude = newLongitude;
        boolean available = latitude != null && longitude != null;
        views.coordinatesText.setVisibility(available ? View.VISIBLE : View.GONE);
        views.removeGpsButton.setVisibility(available ? View.VISIBLE : View.GONE);
        if (available) {
            views.coordinatesText.setText(getString(R.string.coordinates, latitude, longitude));
        }
    }

    /** Explains a refused permission, with a settings link when Android will not ask again. */
    private void showPermissionMessage(@StringRes int message, String permission) {
        if (shouldShowRequestPermissionRationale(permission)) {
            showMessage(message);
        } else {
            messageBar(message).setAction(R.string.settings, v -> openSettings(
                    new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            Uri.fromParts("package", getPackageName(), null)))).show();
        }
    }

    private void openSettings(Intent intent) {
        try {
            startActivity(intent);
        } catch (ActivityNotFoundException e) {
            Log.w(TAG, "No settings screen for this request", e);
        }
    }

    // ---------------------------------------------------------------- submit

    private void submit() {
        String title = textOf(views.titleInput).trim();
        String category = views.categoryInput.getText().toString();
        String description = textOf(views.descriptionInput).trim();
        String address = textOf(views.addressInput).trim();
        boolean hasGps = latitude != null && longitude != null;

        boolean valid = check(views.titleLayout, title.length() >= 5, R.string.error_title);
        valid &= check(views.categoryLayout, ReportCategory.ALL.contains(category),
                R.string.error_category);
        valid &= check(views.descriptionLayout, description.length() >= 10,
                R.string.error_description);
        valid &= check(views.addressLayout, !address.isEmpty() || hasGps,
                R.string.error_location);
        if (!valid) {
            showMessage(R.string.error_form);
            return;
        }

        Report report = new Report();
        report.setUserId(currentUser.getId());
        report.setTitle(title);
        report.setCategory(category);
        report.setDescription(description);
        report.setImagePath(photoPath);
        report.setLocationName(address.isEmpty() ? null : address);
        report.setCoordinates(latitude, longitude);

        views.submitButton.setEnabled(false);
        try {
            long id = repository.submitReport(report);
            photoPath = null; // The saved report owns the photo file now.
            clearForm();
            Toast.makeText(this, R.string.report_submitted, Toast.LENGTH_LONG).show();
            openReport(id);
        } catch (android.database.SQLException e) {
            Log.e(TAG, "Could not save the report", e);
            showMessage(R.string.error_save);
        } finally {
            views.submitButton.setEnabled(true);
        }
    }

    private void clearForm() {
        locationHelper.cancel();
        setLocationBusy(false);
        views.titleInput.setText("");
        views.categoryInput.setText("", false);
        views.descriptionInput.setText("");
        views.addressInput.setText("");
        setCoordinates(null, null);
        showPhoto();
        views.getRoot().clearFocus();
        views.scroll.scrollTo(0, 0);
    }

    @Override
    protected void onDestroy() {
        if (locationHelper != null) {
            locationHelper.cancel();
        }
        if (isFinishing()) {
            ImageUtils.delete(photoPath); // The report was never submitted.
        }
        super.onDestroy();
    }
}
