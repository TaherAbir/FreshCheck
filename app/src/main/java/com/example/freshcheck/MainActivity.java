package com.example.freshcheck;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;
import androidx.work.ExistingPeriodicWorkPolicy;
import java.util.concurrent.TimeUnit;
import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;
import androidx.work.ExistingPeriodicWorkPolicy;

import java.util.concurrent.TimeUnit;

public class MainActivity extends AppCompatActivity {

    private TextView txtTotal;
    private TextView txtExpiring;

    private Button btnAdd;
    private Button btnList;
    private Button btnStats;

    private DatabaseHelper databaseHelper;

    private static final int NOTIFICATION_PERMISSION_CODE = 100;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // Initialisation SQLite
        databaseHelper = new DatabaseHelper(this);

        // Connexion des éléments XML
        txtTotal = findViewById(R.id.txtTotal);
        txtExpiring = findViewById(R.id.txtExpiring);

        btnAdd = findViewById(R.id.btnAdd);
        btnList = findViewById(R.id.btnList);
        btnStats = findViewById(R.id.btnStats);

        // Création du canal de notifications
        NotificationHelper.createChannel(this);

        // Demande de permission Android
        requestNotificationPermission();

        // Programmation des notifications automatiques
        scheduleExpirationCheck();

        // Ajouter un aliment
        btnAdd.setOnClickListener(v -> {
            Intent intent = new Intent(
                    MainActivity.this,
                    AddFoodActivity.class
            );
            startActivity(intent);
        });

        // Mes aliments
        btnList.setOnClickListener(v -> {
            Intent intent = new Intent(
                    MainActivity.this,
                    FoodListActivity.class
            );
            startActivity(intent);
        });

        // Mes statistiques
        btnStats.setOnClickListener(v -> {
            Intent intent = new Intent(
                    MainActivity.this,
                    StatsActivity.class
            );
            startActivity(intent);
        });

        // Actualisation des statistiques
        updateStatistics();
    }

    // Demander l'autorisation des notifications
    private void requestNotificationPermission() {

        if (Build.VERSION.SDK_INT >= 33) {

            if (ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED) {

                ActivityCompat.requestPermissions(
                        this,
                        new String[]{
                                Manifest.permission.POST_NOTIFICATIONS
                        },
                        NOTIFICATION_PERMISSION_CODE
                );
            }
        }
    }

    // Programmer la vérification toutes les 24 heures
    private void scheduleExpirationCheck() {

        PeriodicWorkRequest workRequest =
                new PeriodicWorkRequest.Builder(
                        ExpirationWorker.class,
                        24,
                        TimeUnit.HOURS
                ).build();

        WorkManager.getInstance(getApplicationContext())
                .enqueueUniquePeriodicWork(
                        "FreshCheckExpirationWork",
                        ExistingPeriodicWorkPolicy.KEEP,
                        workRequest
                );
    }

    // Actualiser les statistiques
    private void updateStatistics() {

        int total = databaseHelper.getFoodCount();

        int expiring = databaseHelper.getExpiringSoonCount();

        txtTotal.setText(String.valueOf(total));

        txtExpiring.setText(String.valueOf(expiring));
    }

    // Actualiser au retour sur l'accueil
    @Override
    protected void onResume() {
        super.onResume();

        if (databaseHelper != null) {
            updateStatistics();
        }
    }
}
