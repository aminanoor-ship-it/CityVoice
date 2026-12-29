package com.cityvoice.app.activities;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.cityvoice.app.R;
import com.cityvoice.app.databinding.ActivityPhotoViewerBinding;
import com.cityvoice.app.utils.ImageUtils;

/** Shows a report photo on the full screen. */
public class PhotoViewerActivity extends AppCompatActivity {
    public static final String EXTRA_PATH = "path";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        ActivityPhotoViewerBinding views = ActivityPhotoViewerBinding.inflate(getLayoutInflater());
        setContentView(views.getRoot());
        views.photo.setTag(R.id.tag_fit_photo, true);
        ImageUtils.load(views.photo, getIntent().getStringExtra(EXTRA_PATH), 1600,
                R.drawable.ic_gallery);
        views.closeButton.setOnClickListener(v -> finish());
    }
}
