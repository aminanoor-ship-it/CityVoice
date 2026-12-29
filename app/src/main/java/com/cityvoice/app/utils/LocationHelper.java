package com.cityvoice.app.utils;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.Context;
import android.content.pm.PackageManager;
import android.location.Address;
import android.location.Geocoder;
import android.location.Location;
import android.location.LocationManager;
import android.os.Build;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.location.LocationManagerCompat;
import androidx.core.os.CancellationSignal;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Gets one current position from the phone's own location service. */
public class LocationHelper {
    public static final String[] PERMISSIONS = {
            Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION};

    public interface Callback {
        void onLocation(@NonNull Location location, @Nullable String address);

        void onUnavailable();
    }

    private final Context context;
    private final LocationManager manager;
    @Nullable private CancellationSignal cancellation;
    private int waiting;

    public LocationHelper(Context context) {
        this.context = context.getApplicationContext();
        manager = (LocationManager) context.getSystemService(Context.LOCATION_SERVICE);
    }

    /** Approximate location is enough, so either permission is accepted. */
    public boolean hasPermission() {
        return isGranted(Manifest.permission.ACCESS_COARSE_LOCATION) || hasFinePermission();
    }

    private boolean hasFinePermission() {
        return isGranted(Manifest.permission.ACCESS_FINE_LOCATION);
    }

    private boolean isGranted(String permission) {
        return ContextCompat.checkSelfPermission(context, permission)
                == PackageManager.PERMISSION_GRANTED;
    }

    public boolean isLocationEnabled() {
        return LocationManagerCompat.isLocationEnabled(manager);
    }

    /** Asks every available provider at once and uses the first position that arrives. */
    @SuppressLint("MissingPermission") // Callers check hasPermission() first.
    public void requestCurrentLocation(Callback callback) {
        cancel();
        List<String> providers = new ArrayList<>();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            addIfEnabled(providers, LocationManager.FUSED_PROVIDER);
        }
        addIfEnabled(providers, LocationManager.NETWORK_PROVIDER);
        if (hasFinePermission()) {
            addIfEnabled(providers, LocationManager.GPS_PROVIDER);
        }
        if (providers.isEmpty()) {
            callback.onUnavailable();
            return;
        }
        CancellationSignal signal = new CancellationSignal();
        cancellation = signal;
        waiting = providers.size();
        for (String provider : providers) {
            LocationManagerCompat.getCurrentLocation(manager, provider, signal,
                    ContextCompat.getMainExecutor(context), location -> {
                        if (cancellation != signal) {
                            return; // Finished or cancelled already.
                        }
                        waiting--;
                        Location result = location;
                        if (result == null && waiting == 0) {
                            result = lastKnown(providers);
                        }
                        if (result != null) {
                            cancel();
                            findAddress(result, callback);
                        } else if (waiting == 0) {
                            cancel();
                            callback.onUnavailable();
                        }
                    });
        }
    }

    private void addIfEnabled(List<String> providers, String provider) {
        if (manager.getAllProviders().contains(provider) && manager.isProviderEnabled(provider)) {
            providers.add(provider);
        }
    }

    @Nullable
    @SuppressLint("MissingPermission")
    private Location lastKnown(List<String> providers) {
        Location best = null;
        for (String provider : providers) {
            Location location = manager.getLastKnownLocation(provider);
            if (location != null && (best == null || location.getTime() > best.getTime())) {
                best = location;
            }
        }
        return best;
    }

    /** Looks up a street address if the phone offers that service; it may need the internet. */
    @SuppressWarnings("deprecation") // The replacement exists only from Android 13.
    private void findAddress(Location location, Callback callback) {
        AppExecutors.background(() -> {
            String address = null;
            if (Geocoder.isPresent()) {
                try {
                    List<Address> found = new Geocoder(context, Locale.getDefault())
                            .getFromLocation(location.getLatitude(), location.getLongitude(), 1);
                    if (found != null && !found.isEmpty()) {
                        address = found.get(0).getAddressLine(0);
                    }
                } catch (IOException | IllegalArgumentException e) {
                    address = null; // Offline: the coordinates are still used.
                }
            }
            String result = address;
            AppExecutors.main(() -> callback.onLocation(location, result));
        });
    }

    public void cancel() {
        if (cancellation != null) {
            CancellationSignal signal = cancellation;
            cancellation = null;
            signal.cancel();
        }
    }
}
