package com.izzahiskandar.usafe.activities;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import android.widget.ArrayAdapter;
import android.widget.Spinner;

import androidx.appcompat.widget.SearchView;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.izzahiskandar.usafe.R;
import com.izzahiskandar.usafe.adapter.HazardAdapter;
import com.izzahiskandar.usafe.models.Hazard;

import java.util.ArrayList;
import java.util.List;

public class MyReportsActivity extends AppCompatActivity {

    private RecyclerView recyclerReports;
    private HazardAdapter adapter;
    private List<Hazard> hazardList;
    private FirebaseFirestore db;
    private SearchView searchView;
    private Spinner spFilter;

    // Original data from Firestore
    private List<Hazard> allHazards;

    // Refresh reports after EditReportActivity closes
    private final ActivityResultLauncher<Intent> editLauncher =
            registerForActivityResult(
                    new ActivityResultContracts.StartActivityForResult(),
                    result -> {

                        if (result.getResultCode() == RESULT_OK) {
                            loadReports();


                        }

                    });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_my_reports);

        searchView = findViewById(R.id.searchView);
        spFilter = findViewById(R.id.spFilter);

        recyclerReports = findViewById(R.id.recyclerReports);
        recyclerReports.setLayoutManager(new LinearLayoutManager(this));

        hazardList = new ArrayList<>();

        allHazards = new ArrayList<>();

        String[] filters = {
                "All",
                "Road Hazard",
                "Flood",
                "Fire",
                "Fallen Tree",
                "Landslide",
                "Other"
        };

        ArrayAdapter<String> filterAdapter =
                new ArrayAdapter<>(
                        this,
                        android.R.layout.simple_spinner_dropdown_item,
                        filters);

        spFilter.setAdapter(filterAdapter);

        db = FirebaseFirestore.getInstance();

        adapter = new HazardAdapter(
                hazardList,
                new HazardAdapter.OnReportActionListener() {

                    @Override
                    public void onEdit(Hazard hazard) {

                        Intent intent = new Intent(
                                MyReportsActivity.this,
                                EditReportActivity.class);

                        intent.putExtra("isEdit", true);
                        intent.putExtra("documentId", hazard.getDocumentId());
                        intent.putExtra("category", hazard.getCategory());
                        intent.putExtra("description", hazard.getDescription());
                        intent.putExtra("latitude", hazard.getLatitude());
                        intent.putExtra("longitude", hazard.getLongitude());
                        intent.putExtra("imageUrl", hazard.getImageUrl());

                        editLauncher.launch(intent);

                    }

                    @Override
                    public void onDelete(Hazard hazard) {

                        new AlertDialog.Builder(MyReportsActivity.this)
                                .setTitle("Delete Report")
                                .setMessage("Are you sure you want to delete this report?")
                                .setPositiveButton("Delete", (dialog, which) -> {

                                    db.collection("hazards")
                                            .document(hazard.getDocumentId())
                                            .delete()
                                            .addOnSuccessListener(unused -> {

                                                hazardList.remove(hazard);
                                                adapter.notifyDataSetChanged();

                                                Toast.makeText(
                                                        MyReportsActivity.this,
                                                        "Report deleted successfully!",
                                                        Toast.LENGTH_SHORT
                                                ).show();

                                            })
                                            .addOnFailureListener(e ->

                                                    Toast.makeText(
                                                            MyReportsActivity.this,
                                                            e.getMessage(),
                                                            Toast.LENGTH_LONG
                                                    ).show());

                                })
                                .setNegativeButton("Cancel", null)
                                .show();

                    }
                });

        recyclerReports.setAdapter(adapter);

        searchView.setOnQueryTextListener(new SearchView.OnQueryTextListener() {


            @Override
            public boolean onQueryTextSubmit(String query) {
                return false;
            }

            @Override
            public boolean onQueryTextChange(String newText) {

                filterReports();

                return true;
            }

        });

        spFilter.setOnItemSelectedListener(
                new android.widget.AdapterView.OnItemSelectedListener() {

                    @Override
                    public void onItemSelected(
                            android.widget.AdapterView<?> parent,
                            android.view.View view,
                            int position,
                            long id) {

                        filterReports();

                    }

                    @Override
                    public void onNothingSelected(
                            android.widget.AdapterView<?> parent) {

                    }
                });

        BottomNavigationView bottomNavigation =
                findViewById(R.id.bottomNavigation);

        bottomNavigation.setSelectedItemId(R.id.nav_reports);

        bottomNavigation.setOnItemSelectedListener(item -> {

            if (item.getItemId() == R.id.nav_home) {

                startActivity(new Intent(
                        MyReportsActivity.this,
                        HomeActivity.class));
                finish();
                return true;
            }

            if (item.getItemId() == R.id.nav_report) {

                startActivity(new Intent(
                        MyReportsActivity.this,
                        ReportHazardActivity.class));
                finish();
                return true;
            }

            if (item.getItemId() == R.id.nav_reports) {
                return true;
            }

            if (item.getItemId() == R.id.nav_about) {

                startActivity(new Intent(
                        MyReportsActivity.this,
                        AboutActivity.class));
                finish();
                return true;
            }

            return false;
        });

        loadReports();
    }

    private void loadReports() {

        db.collection("hazards")
                .orderBy("timestamp")
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {

                    allHazards.clear();
                    hazardList.clear();

                    for (QueryDocumentSnapshot document : queryDocumentSnapshots) {

                        Hazard hazard = document.toObject(Hazard.class);

                        hazard.setDocumentId(document.getId());

                        allHazards.add(hazard);
                    }

                    hazardList.addAll(allHazards);

                    adapter.notifyDataSetChanged();

                });

    }

    private void filterReports() {

        String keyword = searchView.getQuery().toString().trim().toLowerCase();

        String selectedCategory = spFilter.getSelectedItem().toString();

        hazardList.clear();

        for (Hazard hazard : allHazards) {

            boolean matchesSearch =
                    hazard.getCategory().toLowerCase().contains(keyword)
                            || hazard.getDescription().toLowerCase().contains(keyword);

            boolean matchesFilter =
                    selectedCategory.equals("All")
                            || hazard.getCategory().equalsIgnoreCase(selectedCategory);

            if (matchesSearch && matchesFilter) {
                hazardList.add(hazard);
            }
        }

        adapter.notifyDataSetChanged();
    }
}