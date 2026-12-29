package com.cityvoice.app.utils;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.net.Uri;
import android.util.Log;
import android.util.LruCache;
import android.widget.ImageView;

import androidx.annotation.Nullable;
import androidx.core.content.FileProvider;
import androidx.exifinterface.media.ExifInterface;

import com.cityvoice.app.R;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.UUID;

/** Saves report photos in the app's private storage and loads them for display. */
public final class ImageUtils {
    private static final String TAG = "ImageUtils";
    private static final int MAX_SIDE = 1600;

    private static final LruCache<String, Bitmap> CACHE =
            new LruCache<String, Bitmap>((int) (Runtime.getRuntime().maxMemory() / 1024 / 8)) {
                @Override
                protected int sizeOf(String key, Bitmap bitmap) {
                    return bitmap.getByteCount() / 1024;
                }
            };

    private ImageUtils() { }

    // ---------------------------------------------------------------- saving

    /** Creates an empty file for the camera app to write a full-size photo into. */
    public static File createCameraFile(Context context) throws IOException {
        File directory = ensureDirectory(new File(context.getCacheDir(), "camera"));
        return File.createTempFile("photo_", ".jpg", directory);
    }

    public static Uri uriForCameraFile(Context context, File file) {
        return FileProvider.getUriForFile(context,
                context.getPackageName() + ".fileprovider", file);
    }

    /**
     * Copies a gallery or camera photo into app storage, resized and turned upright.
     * Call from a background thread. Returns the absolute path of the saved file.
     */
    public static String savePhoto(Context context, Uri source) throws IOException {
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inJustDecodeBounds = true;
        try (InputStream in = open(context, source)) {
            BitmapFactory.decodeStream(in, null, options);
        }
        if (options.outWidth <= 0 || options.outHeight <= 0) {
            throw new IOException("The selected file is not a readable image");
        }
        options.inSampleSize = sampleSize(options.outWidth, options.outHeight, MAX_SIDE);
        options.inJustDecodeBounds = false;

        Bitmap bitmap;
        try (InputStream in = open(context, source)) {
            bitmap = BitmapFactory.decodeStream(in, null, options);
        }
        if (bitmap == null) {
            throw new IOException("The selected image could not be decoded");
        }
        int rotation;
        try (InputStream in = open(context, source)) {
            rotation = new ExifInterface(in).getRotationDegrees();
        }
        bitmap = resizeAndRotate(bitmap, rotation);

        File file = newPhotoFile(context);
        try (OutputStream out = new FileOutputStream(file)) {
            if (!bitmap.compress(Bitmap.CompressFormat.JPEG, 85, out)) {
                throw new IOException("The photo could not be written");
            }
        } catch (IOException e) {
            delete(file.getAbsolutePath());
            throw e;
        }
        return file.getAbsolutePath();
    }

    private static InputStream open(Context context, Uri uri) throws IOException {
        InputStream in = context.getContentResolver().openInputStream(uri);
        if (in == null) {
            throw new IOException("The selected image could not be opened");
        }
        return in;
    }

    private static Bitmap resizeAndRotate(Bitmap bitmap, int rotation) {
        float scale = Math.min(1f,
                (float) MAX_SIDE / Math.max(bitmap.getWidth(), bitmap.getHeight()));
        if (scale == 1f && rotation == 0) {
            return bitmap;
        }
        Matrix matrix = new Matrix();
        matrix.postScale(scale, scale);
        matrix.postRotate(rotation);
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.getWidth(), bitmap.getHeight(),
                matrix, true);
    }

    /** Copies a bundled demo photo from assets. Returns null if that fails. */
    @Nullable
    public static String copySample(Context context, String assetName) {
        try (InputStream in = context.getAssets().open("samples/" + assetName)) {
            File file = newPhotoFile(context);
            try (OutputStream out = new FileOutputStream(file)) {
                byte[] buffer = new byte[8192];
                int count;
                while ((count = in.read(buffer)) != -1) {
                    out.write(buffer, 0, count);
                }
            }
            return file.getAbsolutePath();
        } catch (IOException e) {
            Log.w(TAG, "Could not copy sample photo " + assetName, e);
            return null;
        }
    }

    public static void delete(@Nullable String path) {
        if (path != null && !new File(path).delete()) {
            Log.w(TAG, "Could not delete an unused photo");
        }
    }

    private static File newPhotoFile(Context context) throws IOException {
        File directory = ensureDirectory(new File(context.getFilesDir(), "report_images"));
        return new File(directory, UUID.randomUUID() + ".jpg");
    }

    private static File ensureDirectory(File directory) throws IOException {
        if (!directory.isDirectory() && !directory.mkdirs()) {
            throw new IOException("Could not create " + directory);
        }
        return directory;
    }

    // --------------------------------------------------------------- loading

    /** Loads a saved photo in the background, or shows the fallback icon when there is none. */
    public static void load(ImageView view, @Nullable String path, int maxSide, int fallbackIcon) {
        String key = path + "@" + maxSide;
        view.setTag(R.id.tag_image_key, key);
        Bitmap cached = path == null ? null : CACHE.get(key);
        if (cached != null) {
            showPhoto(view, cached);
            return;
        }
        view.setScaleType(ImageView.ScaleType.CENTER);
        view.setImageResource(fallbackIcon);
        if (path == null) {
            return;
        }
        AppExecutors.background(() -> {
            Bitmap bitmap = decode(path, maxSide);
            if (bitmap == null) {
                return;
            }
            CACHE.put(key, bitmap);
            AppExecutors.main(() -> {
                // The row may have been reused for another report in the meantime.
                if (key.equals(view.getTag(R.id.tag_image_key))) {
                    showPhoto(view, bitmap);
                }
            });
        });
    }

    private static void showPhoto(ImageView view, Bitmap bitmap) {
        boolean fullScreen = Boolean.TRUE.equals(view.getTag(R.id.tag_fit_photo));
        view.setScaleType(fullScreen
                ? ImageView.ScaleType.FIT_CENTER : ImageView.ScaleType.CENTER_CROP);
        view.setImageBitmap(bitmap);
    }

    @Nullable
    private static Bitmap decode(String path, int maxSide) {
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(path, options);
        if (options.outWidth <= 0) {
            return null;
        }
        options.inSampleSize = sampleSize(options.outWidth, options.outHeight, maxSide);
        options.inJustDecodeBounds = false;
        return BitmapFactory.decodeFile(path, options);
    }

    /** Largest power of two that keeps the longer side at or above maxSide. */
    static int sampleSize(int width, int height, int maxSide) {
        int size = 1;
        while (Math.max(width, height) / (size * 2) >= maxSide) {
            size *= 2;
        }
        return size;
    }
}
