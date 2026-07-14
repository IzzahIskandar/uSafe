package com.izzahiskandar.usafe.activities;

import android.Manifest;
import android.app.ProgressDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Spinner;
import android.widget.Toast;
import com.bumptech.glide.Glide;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;

import com.cloudinary.android.MediaManager;
import com.cloudinary.android.callback.ErrorInfo;
import com.cloudinary.android.callback.UploadCallback;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.Marker;
import com.google.android.gms.maps.model.MarkerOptions;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.firebase.firestore.FirebaseFirestore;
import com.izzahiskandar.usafe.R;

import java.util.HashMap;
import java.util.Map;

public class EditReportActivity extends AppCompatActivity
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

    private String documentId;
    private String oldImageUrl;
    private String oldCategory;
    private String oldDescription;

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

        progressDialog = new ProgressDialog(this);
        progressDialog.setCancelable(false);
        progressDialog.setMessage("Uploading report...");

        imgHazard = findViewById(R.id.imgHazard);
        btnChooseImage = findViewById(R.id.btnChooseImage);
        btnSubmit = findViewById(R.id.btnSubmit);
        btnSubmit.setText("Update Report");

        spCategory = findViewById(R.id.spCategory);
        etDescription = findViewById(R.id.etDescription);

        db = FirebaseFirestore.getInstance();
        documentId = getIntent().getStringExtra("documentId");
        oldCategory = getIntent().getStringExtra("category");
        oldDescription = getIntent().getStringExtra("description");
        oldImageUrl = getIntent().getStringExtra("imageUrl");

        latitude = getIntent().getDoubleExtra("latitude", 0);
        longitude = getIntent().getDoubleExtra("longitude", 0);

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);

        // Bottom Navigation
        BottomNavigationView bottomNavigation =
                findViewById(R.id.bottomNavigation);

        bottomNavigation.setSelectedItemId(R.id.nav_report);

        bottomNavigation.setOnItemSelectedListener(item -> {

            if (item.getItemId() == R.id.nav_home) {

                startActivity(new Intent(
                        EditReportActivity.this,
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
                        EditReportActivity.this,
                        MyReportsActivity.class));
                finish();
                return true;
            }

            if (item.getItemId() == R.id.nav_about) {

                startActivity(new Intent(
                        EditReportActivity.this,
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
        etDescription.setText(oldDescription);
        Glide.with(this)
                .load(oldImageUrl)
                .placeholder(android.R.drawable.ic_menu_gallery)
                .into(imgHazard);

        for (int i = 0; i < spCategory.getCount(); i++) {

            String item = spCategory.getItemAtPosition(i).toString();

            if (item.contains(oldCategory)) {
                spCategory.setSelection(i);
                break;
            }

        }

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

                imageUrl = oldImageUrl;

                saveToFirestore();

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
                    .setTitle("Update Report")
                    .setMessage("Are you sure you want to update this report?")
                    .setPositiveButton("Update", (dialog, which) -> {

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
                                EditReportActivity.this,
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
                .document(documentId)
                .update(report)
                .addOnSuccessListener(documentReference -> {

                    progressDialog.dismiss();   // ← Add this

                    Toast.makeText(
                            this,
                            "Report updated successfully!",
                            Toast.LENGTH_SHORT
                    ).show();

                    setResult(RESULT_OK);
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

                        LatLng current;

                        if (latitude != 0 && longitude != 0) {

                            current = new LatLng(latitude, longitude);

                        } else {

                            current = new LatLng(
                                    location.getLatitude(),
                                    location.getLongitude());

                        }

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
                                    EditReportActivity.this,
                                    "📍 Hazard location selected.",
                                    Toast.LENGTH_SHORT
                            ).show();

                        });
                    }

                });

    }
}