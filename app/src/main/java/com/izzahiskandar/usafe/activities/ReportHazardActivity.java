package com.izzahiskandar.usafe.activities;

import android.net.Uri;
import android.os.Bundle;
import android.widget.Button;
import android.widget.ImageView;
import android.app.ProgressDialog;
import androidx.appcompat.app.AlertDialog;
import android.content.Intent;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import androidx.appcompat.widget.SearchView;

import android.location.Address;
import android.location.Geocoder;
import android.widget.Toast;

import java.io.IOException;
import java.util.List;
import java.util.Locale;

import com.izzahiskandar.usafe.R;

import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.Marker;
import com.google.android.gms.maps.model.MarkerOptions;
import com.google.android.material.bottomnavigation.BottomNavigationView;

import android.Manifest;
import android.content.pm.PackageManager;
import android.location.Location;
import android.util.Log;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.core.app.ActivityCompat;

import com.cloudinary.android.MediaManager;
import com.cloudinary.android.callback.ErrorInfo;
import com.cloudinary.android.callback.UploadCallback;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;

public class ReportHazardActivity extends AppCompatActivity
        implements OnMapReadyCallback {

    private ImageView imgHazard;
    private Button btnChooseImage;
    private Button btnSubmit;

    private Spinner spCategory;
    private EditText etDescription;

    private Uri imageUri;
    private String imageUrl = "";

    private FirebaseFirestore db;
    private FusedLocationProviderClient fusedLocationClient;

    private double latitude = 0;
    private double longitude = 0;

    private GoogleMap mMap;
    private Marker selectedMarker;

    private SearchView searchLocation;

    private ProgressDialog progressDialog;

    private static final int LOCATION_PERMISSION = 200;

    private final ActivityResultLauncher<String> imagePicker =
            registerForActivityResult(
                    new ActivityResultContracts.GetContent(),
                    uri -> {
                        if (uri != null) {
                            imageUri = uri;
                            imgHazard.setImageURI(uri);
                        }
                    });



    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_report_hazard);

        searchLocation = findViewById(R.id.searchLocation);

        searchLocation.setOnQueryTextListener(new SearchView.OnQueryTextListener() {

            @Override
            public boolean onQueryTextSubmit(String query) {

                if (query == null || query.trim().isEmpty()) {
                    return false;
                }

                Geocoder geocoder = new Geocoder(
                        ReportHazardActivity.this,
                        Locale.getDefault());

                try {

                    List<Address> addresses =
                            geocoder.getFromLocationName(query, 1);

                    if (addresses != null && !addresses.isEmpty()) {

                        Address address = addresses.get(0);

                        LatLng location = new LatLng(
                                address.getLatitude(),
                                address.getLongitude());

                        mMap.animateCamera(
                                CameraUpdateFactory.newLatLngZoom(location, 17f));

                        if (selectedMarker != null) {
                            selectedMarker.remove();
                        }

                        selectedMarker = mMap.addMarker(
                                new MarkerOptions()
                                        .position(location)
                                        .title("Selected Location"));

                        latitude = location.latitude;
                        longitude = location.longitude;

                    } else {

                        Toast.makeText(
                                ReportHazardActivity.this,
                                "Location not found",
                                Toast.LENGTH_SHORT
                        ).show();

                    }

                } catch (IOException e) {

                    Toast.makeText(
                            ReportHazardActivity.this,
                            "Search failed",
                            Toast.LENGTH_SHORT
                    ).show();

                }

                return false;
            }

            @Override
            public boolean onQueryTextChange(String newText) {
                return false;
            }
        });

        progressDialog = new ProgressDialog(this);
        progressDialog.setCancelable(false);
        progressDialog.setMessage("Uploading report...");

        imgHazard = findViewById(R.id.imgHazard);
        btnChooseImage = findViewById(R.id.btnChooseImage);
        btnSubmit = findViewById(R.id.btnSubmit);

        spCategory = findViewById(R.id.spCategory);
        etDescription = findViewById(R.id.etDescription);

        db = FirebaseFirestore.getInstance();
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);

        // Bottom Navigation
        BottomNavigationView bottomNavigation =
                findViewById(R.id.bottomNavigation);

        bottomNavigation.setSelectedItemId(R.id.nav_report);

        bottomNavigation.setOnItemSelectedListener(item -> {

            if (item.getItemId() == R.id.nav_home) {

                startActivity(new Intent(
                        ReportHazardActivity.this,
                        HomeActivity.class));
                overridePendingTransition(0, 0);

                finish();
                return true;
            }

            if (item.getItemId() == R.id.nav_report) {
                return true;
            }

            if (item.getItemId() == R.id.nav_reports) {

                startActivity(new Intent(
                        ReportHazardActivity.this,
                        MyReportsActivity.class));
                finish();
                return true;
            }

            if (item.getItemId() == R.id.nav_about) {

                startActivity(new Intent(
                        ReportHazardActivity.this,
                        AboutActivity.class));
                finish();
                return true;
            }

            return false;
        });

        SupportMapFragment mapFragment =
                (SupportMapFragment) getSupportFragmentManager()
                        .findFragmentById(R.id.reportMap);

        if (mapFragment != null) {
            mapFragment.getMapAsync(this);
        }

        String[] categories = {
                "🚧 Road Hazard",
                "🌊 Flood",
                "🌳 Fallen Tree",
                "⛰️ Landslide",
                "🔥 Fire",
                "⚠️ Other"
        };

        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_dropdown_item,
                categories);

        spCategory.setAdapter(adapter);

        btnChooseImage.setOnClickListener(v ->
                imagePicker.launch("image/*"));

        btnSubmit.setOnClickListener(v -> {

            if (selectedMarker == null) {
                Toast.makeText(
                        this,
                        "Please select a hazard location on the map.",
                        Toast.LENGTH_SHORT
                ).show();
                return;
            }

            if (imageUri == null) {
                Toast.makeText(
                        this,
                        "Please choose an image.",
                        Toast.LENGTH_SHORT
                ).show();
                return;
            }

            if (etDescription.getText().toString().trim().isEmpty()) {
                Toast.makeText(
                        this,
                        "Please enter a description.",
                        Toast.LENGTH_SHORT
                ).show();
                return;
            }

            new AlertDialog.Builder(this)
                    .setTitle("Submit Report")
                    .setMessage("Are you sure you want to submit this hazard report?")
                    .setPositiveButton("Submit", (dialog, which) -> {

                        // Show loading dialog
                        progressDialog.show();

                        // Start upload process
                        uploadImageToCloudinary();

                    })
                    .setNegativeButton("Cancel", null)
                    .show();

        });
    }

    private void getCurrentLocation() {

        if (ActivityCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {

            ActivityCompat.requestPermissions(
                    this,
                    new String[]{
                            Manifest.permission.ACCESS_FINE_LOCATION
                    },
                    LOCATION_PERMISSION);

            return;
        }

        fusedLocationClient.getLastLocation()
                .addOnSuccessListener(location -> {

                    if (location != null) {

                        latitude = location.getLatitude();
                        longitude = location.getLongitude();

                    }

                    // Upload image after getting location
                    uploadImageToCloudinary();

                });

    }

    private void uploadImageToCloudinary() {

        if (imageUri == null) {
            Toast.makeText(this, "Please choose an image.", Toast.LENGTH_SHORT).show();
            return;
        }

        MediaManager.get()
                .upload(imageUri)
                .unsigned("usafe_hazards")
                .callback(new UploadCallback() {

                    @Override
                    public void onStart(String requestId) {
                        Log.d("Cloudinary", "Upload started");
                    }

                    @Override
                    public void onProgress(String requestId, long bytes, long totalBytes) {
                        Log.d("Cloudinary", "Progress: " + bytes + "/" + totalBytes);
                    }

                    @Override
                    public void onSuccess(String requestId, Map resultData) {

                        imageUrl = resultData.get("secure_url").toString();

                        saveToFirestore();
                    }

                    @Override
                    public void onError(String requestId, ErrorInfo error) {

                        progressDialog.dismiss();

                        Log.e("Cloudinary", "ERROR: " + error.getDescription());

                        Toast.makeText(
                                ReportHazardActivity.this,
                                error.getDescription(),
                                Toast.LENGTH_LONG
                        ).show();
                    }

                    @Override
                    public void onReschedule(String requestId, ErrorInfo error) {
                        Log.d("Cloudinary", "RESCHEDULE");
                    }
                })
                .dispatch();


    }

    private void saveToFirestore() {

        Log.d("Firestore", "saveToFirestore() called");

        if (etDescription.getText().toString().trim().isEmpty()) {

            Toast.makeText(
                    this,
                    "Please enter a description.",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        HashMap<String, Object> report = new HashMap<>();

        String category = spCategory.getSelectedItem().toString();

// Remove emoji before saving
        category = category.replace("🚧 ", "")
                .replace("🌊 ", "")
                .replace("🌳 ", "")
                .replace("⛰️ ", "")
                .replace("🔥 ", "")
                .replace("⚠️ ", "");

        report.put("category", category);
        report.put("description", etDescription.getText().toString().trim());
        report.put("latitude", latitude);
        report.put("longitude", longitude);
        report.put("imageUrl", imageUrl);
        report.put("timestamp", System.currentTimeMillis());

        Log.d("Firestore", "Uploading report...");
        Log.d("Firestore", report.toString());

        db.collection("hazards")
                .add(report)
                .addOnSuccessListener(documentReference -> {

                    progressDialog.dismiss();   // ← Add this

                    Toast.makeText(
                            this,
                            "Report submitted successfully!",
                            Toast.LENGTH_SHORT
                    ).show();

                    finish();

                })
                .addOnFailureListener(e -> {

                    progressDialog.dismiss();   // ← Add this

                    Toast.makeText(
                            this,
                            e.getMessage(),
                            Toast.LENGTH_LONG
                    ).show();

                });

    }

    @Override
    public void onRequestPermissionsResult(
            int requestCode,
            @NonNull String[] permissions,
            @NonNull int[] grantResults) {

        super.onRequestPermissionsResult(
                requestCode,
                permissions,
                grantResults);

        if (requestCode == LOCATION_PERMISSION &&
                grantResults.length > 0 &&
                grantResults[0] == PackageManager.PERMISSION_GRANTED) {

        }

    }

    @Override
    public void onMapReady(GoogleMap googleMap) {

        mMap = googleMap;

        if (ActivityCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {

            return;
        }

        mMap.setMyLocationEnabled(true);

        fusedLocationClient.getLastLocation()
                .addOnSuccessListener(location -> {

                    if (location != null) {

                        LatLng current = new LatLng(
                                location.getLatitude(),
                                location.getLongitude());

                        latitude = current.latitude;
                        longitude = current.longitude;

                        mMap.moveCamera(
                                CameraUpdateFactory.newLatLngZoom(current, 17));

                        selectedMarker = mMap.addMarker(
                                new MarkerOptions()
                                        .position(current)
                                        .title("Hazard Location"));

                        mMap.setOnMapClickListener(latLng -> {

                            latitude = latLng.latitude;
                            longitude = latLng.longitude;

                            if (selectedMarker != null) {
                                selectedMarker.remove();
                            }

                            selectedMarker = mMap.addMarker(
                                    new MarkerOptions()
                                            .position(latLng)
                                            .title("Selected Hazard Location"));

                            Toast.makeText(
                                    ReportHazardActivity.this,
                                    "📍 Hazard location selected.",
                                    Toast.LENGTH_SHORT
                            ).show();

                        });
                    }

                });

    }
}