package com.izzahiskandar.usafe.activities;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Location;
import android.net.Uri;
import android.os.Bundle;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;

import com.bumptech.glide.Glide;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.izzahiskandar.usafe.R;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class ReportDetailsActivity extends AppCompatActivity {

    private ImageView imgHazard;

    private TextView txtCategory;
    private TextView txtDescription;
    private TextView txtLocation;
    private TextView txtDistance;
    private TextView txtTime;

    private Button btnNavigate;

    private FusedLocationProviderClient fusedLocationClient;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_report_details);

        fusedLocationClient =
                LocationServices.getFusedLocationProviderClient(this);

        imgHazard = findViewById(R.id.imgHazard);
        txtCategory = findViewById(R.id.txtCategory);
        txtDescription = findViewById(R.id.txtDescription);
        txtLocation = findViewById(R.id.txtLocation);
        txtDistance = findViewById(R.id.txtDistance);
        txtTime = findViewById(R.id.txtTime);
        btnNavigate = findViewById(R.id.btnNavigate);

        String category = getIntent().getStringExtra("category");
        String description = getIntent().getStringExtra("description");
        String imageUrl = getIntent().getStringExtra("imageUrl");

        double latitude =
                getIntent().getDoubleExtra("latitude", 0);

        double longitude =
                getIntent().getDoubleExtra("longitude", 0);

        long timestamp =
                getIntent().getLongExtra("timestamp", 0);

        txtCategory.setText(category);
        txtDescription.setText(description);

        txtLocation.setText(
                "Latitude : " + latitude +
                        "\nLongitude : " + longitude);

        String date = new SimpleDateFormat(
                "dd MMM yyyy  hh:mm a",
                Locale.getDefault())
                .format(new Date(timestamp));

        txtTime.setText("Reported on : " + date);

        Glide.with(this)
                .load(imageUrl)
                .placeholder(android.R.drawable.ic_menu_gallery)
                .into(imgHazard);

        // Calculate distance
        if (ActivityCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED) {

            fusedLocationClient.getLastLocation()
                    .addOnSuccessListener(location -> {

                        if (location != null) {

                            float[] results = new float[1];

                            Location.distanceBetween(
                                    location.getLatitude(),
                                    location.getLongitude(),
                                    latitude,
                                    longitude,
                                    results);

                            float distance = results[0];

                            if (distance < 1000) {

                                txtDistance.setText(
                                        "📍 " + (int) distance + " m away");

                            } else {

                                txtDistance.setText(
                                        String.format(
                                                Locale.getDefault(),
                                                "📍 %.2f km away",
                                                distance / 1000));

                            }

                        } else {

                            txtDistance.setText(
                                    "📍 Distance unavailable");

                        }

                    });

        } else {

            txtDistance.setText(
                    "📍 Location permission not granted");

        }

        btnNavigate.setOnClickListener(v -> {

            Uri gmmIntentUri = Uri.parse(
                    "google.navigation:q="
                            + latitude + "," + longitude);

            Intent mapIntent = new Intent(
                    Intent.ACTION_VIEW,
                    gmmIntentUri);

            mapIntent.setPackage(
                    "com.google.android.apps.maps");

            if (mapIntent.resolveActivity(getPackageManager()) != null) {

                startActivity(mapIntent);

            } else {

                Intent browserIntent = new Intent(
                        Intent.ACTION_VIEW,
                        Uri.parse(
                                "https://www.google.com/maps/search/?api=1&query="
                                        + latitude + "," + longitude));

                startActivity(browserIntent);
            }

        });
    }
}