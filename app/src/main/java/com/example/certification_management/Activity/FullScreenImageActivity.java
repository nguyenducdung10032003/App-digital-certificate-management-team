package com.example.certification_management.Activity;

import android.os.Bundle;
import android.widget.ImageView;
import androidx.appcompat.app.AppCompatActivity;
import com.bumptech.glide.Glide;
import com.example.certification_management.R;

public class FullScreenImageActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // Use the layout you provided earlier
        setContentView(R.layout.activity_full_screen_image);

        ImageView fullScreenImageView = findViewById(R.id.fullScreenImageView);
        // Get the image URL passed from the previous activity
        String imageUrl = getIntent().getStringExtra("IMAGE_URL");

        if (imageUrl != null && !imageUrl.isEmpty()) {
            // Use Glide to load the image into the ImageView
            Glide.with(this)
                    .load(imageUrl)
                    .into(fullScreenImageView);
        }

        // Set a listener so the user can tap the image to close the full-screen view
        fullScreenImageView.setOnClickListener(v -> finish());
    }
}