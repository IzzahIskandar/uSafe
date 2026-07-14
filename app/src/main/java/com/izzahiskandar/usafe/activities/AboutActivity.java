package com.izzahiskandar.usafe.activities;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.izzahiskandar.usafe.R;

public class AboutActivity extends AppCompatActivity {

    private TextView txtGithub;
    private TextView txtEmail;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_about);

        txtGithub = findViewById(R.id.txtGithub);
        txtEmail = findViewById(R.id.txtEmail);

        // Bottom Navigation
        BottomNavigationView bottomNavigation =
                findViewById(R.id.bottomNavigation);

        bottomNavigation.setSelectedItemId(R.id.nav_about);

        bottomNavigation.setOnItemSelectedListener(item -> {

            if (item.getItemId() == R.id.nav_home) {

                startActivity(new Intent(
                        AboutActivity.this,
                        HomeActivity.class));
                finish();
                return true;
            }

            if (item.getItemId() == R.id.nav_report) {

                startActivity(new Intent(
                        AboutActivity.this,
                        ReportHazardActivity.class));
                finish();
                return true;
            }

            if (item.getItemId() == R.id.nav_reports) {

                startActivity(new Intent(
                        AboutActivity.this,
                        MyReportsActivity.class));
                finish();
                return true;
            }

            if (item.getItemId() == R.id.nav_about) {
                return true;
            }

            return false;
        });

        // GitHub Link
        txtGithub.setOnClickListener(v -> {

            Intent browserIntent = new Intent(
                    Intent.ACTION_VIEW,
                    Uri.parse("https://github.com/IzzahIskandar/uSafe"));

            startActivity(browserIntent);

        });

        // Email Link
        txtEmail.setOnClickListener(v -> {

            Intent emailIntent = new Intent(Intent.ACTION_SENDTO);

            emailIntent.setData(
                    Uri.parse("mailto:izzahiskandar90@gmail.com"));

            emailIntent.putExtra(
                    Intent.EXTRA_SUBJECT,
                    "uSafe Project");

            startActivity(emailIntent);

        });
    }
}