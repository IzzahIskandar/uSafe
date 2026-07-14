package com.izzahiskandar.usafe.activities;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Location;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;

import androidx.appcompat.widget.SearchView;

import android.location.Address;
import android.location.Geocoder;
import android.widget.Toast;

import java.io.IOException;
import java.util.List;
import java.util.Locale;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.Marker;
import com.google.android.gms.maps.model.MarkerOptions;
import com.google.android.gms.tasks.Task;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.izzahiskandar.usafe.R;
import com.izzahiskandar.usafe.models.Hazard;

public class HomeActivity extends AppCompatActivity implements OnMapReadyCallback {

    private GoogleMap mMap;
    private FusedLocationProviderClient fusedLocationClient;
    private FirebaseFirestore db;

    private SearchView searchLocation;

    private static final int LOCATION_PERMISSION_REQUEST = 100;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_home);
        searchLocation = findViewById(R.id.searchLocation);

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);
        db = FirebaseFirestore.getInstance();

        searchLocation.setOnQueryTextListener(new SearchView.OnQueryTextListener() {

            @Override
            public boolean onQueryTextSubmit(String query) {

                if (query == null || query.trim().isEmpty()) {
                    return false;
                }

                Geocoder geocoder = new Geocoder(HomeActivity.this, Locale.getDefault());

                try {

                    List<Address> addresses =
                            geocoder.getFromLocationName(query, 1);

                    if (addresses != null && !addresses.isEmpty()) {

                        Address address = addresses.get(0);

                        LatLng location = new LatLng(
                                address.getLatitude(),
                                address.getLongitude());

                        mMap.animateCamera(
                                CameraUpdateFactory.newLatLngZoom(location, 16f));

                        mMap.addMarker(new MarkerOptions()
                                .position(location)
                                .title(query));

                    } else {

                        Toast.makeText(
                                HomeActivity.this,
                                "Location not found",
                                Toast.LENGTH_SHORT
                        ).show();

                    }

                } catch (IOException e) {

                    Toast.makeText(
                            HomeActivity.this,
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

        BottomNavigationView bottomNavigation =
                findViewById(R.id.bottomNavigation);

        bottomNavigation.setSelectedItemId(R.id.nav_home);

        bottomNavigation.setOnItemSelectedListener(item -> {

            if (item.getItemId() == R.id.nav_home) {
                return true;
            }

            if (item.getItemId() == R.id.nav_report) {
                startActivity(new Intent(
                        HomeActivity.this,
                        ReportHazardActivity.class));
                return true;
            }

            if (item.getItemId() == R.id.nav_reports) {
                startActivity(new Intent(
                        HomeActivity.this,
                        MyReportsActivity.class));
                return true;
            }

            if (item.getItemId() == R.id.nav_about) {
                startActivity(new Intent(
                        HomeActivity.this,
                        AboutActivity.class));
                return true;
            }

            return false;
        });

        SupportMapFragment mapFragment =
                (SupportMapFragment) getSupportFragmentManager()
                        .findFragmentById(R.id.map);

        if (mapFragment != null) {
            mapFragment.getMapAsync(this);
        }
    }

    @Override
    public void onMapReady(@NonNull GoogleMap googleMap) {

        mMap = googleMap;

        if (ActivityCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {

            ActivityCompat.requestPermissions(
                    this,
                    new String[]{Manifest.permission.ACCESS_FINE_LOCATION},
                    LOCATION_PERMISSION_REQUEST);

            return;
        }

        try {
            mMap.setMyLocationEnabled(true);
        } catch (SecurityException e) {
            e.printStackTrace();
        }

        getCurrentLocation();
        loadHazards();

        mMap.setOnInfoWindowClickListener(marker -> {

            Hazard hazard = (Hazard) marker.getTag();

            if (hazard == null) return;

            Intent intent = new Intent(
                    HomeActivity.this,
                    ReportDetailsActivity.class);

            intent.putExtra("category", hazard.getCategory());
            intent.putExtra("description", hazard.getDescription());
            intent.putExtra("imageUrl", hazard.getImageUrl());
            intent.putExtra("latitude", hazard.getLatitude());
            intent.putExtra("longitude", hazard.getLongitude());
            intent.putExtra("timestamp", hazard.getTimestamp());

            startActivity(intent);

        });

    }

    private void getCurrentLocation() {

        if (ActivityCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {
            return;
        }

        Task<Location> task = fusedLocationClient.getLastLocation();

        task.addOnSuccessListener(location -> {

            if (location != null) {

                LatLng current = new LatLng(
                        location.getLatitude(),
                        location.getLongitude());

                mMap.animateCamera(
                        CameraUpdateFactory.newLatLngZoom(current, 17f));
            }

        });
    }

    private void loadHazards() {

        db.collection("hazards")
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {

                    mMap.clear();

                    for (QueryDocumentSnapshot document : queryDocumentSnapshots) {

                        Hazard hazard = document.toObject(Hazard.class);

                        LatLng position = new LatLng(
                                hazard.getLatitude(),
                                hazard.getLongitude());

                        String title;

                        switch (hazard.getCategory()) {

                            case "Fire":
                                title = "🔥 Fire";
                                break;

                            case "Flood":
                                title = "🌊 Flood";
                                break;

                            case "Road Hazard":
                                title = "🚧 Road Hazard";
                                break;

                            case "Fallen Tree":
                                title = "🌳 Fallen Tree";
                                break;

                            case "Landslide":
                                title = "⛰️ Landslide";
                                break;

                            default:
                                title = "⚠️ Other";
                        }

                        Marker marker = mMap.addMarker(
                                new MarkerOptions()
                                        .position(position)
                                        .title(title)
                                        .snippet(hazard.getDescription()));

                        if (marker != null) {
                            marker.setTag(hazard);
                        }

                        if (marker != null) {
                            marker.setTag(hazard);
                        }
                    }

                })
                .addOnFailureListener(Throwable::printStackTrace);
    }

    @Override
    protected void onResume() {
        super.onResume();

        if (mMap != null) {
            loadHazards();
        }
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

        if (requestCode == LOCATION_PERMISSION_REQUEST &&
                grantResults.length > 0 &&
                grantResults[0] == PackageManager.PERMISSION_GRANTED) {

            try {

                mMap.setMyLocationEnabled(true);
                getCurrentLocation();
                loadHazards();

            } catch (SecurityException e) {
                e.printStackTrace();
            }
        }
    }
}