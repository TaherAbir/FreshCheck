package com.example.freshcheck;

import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

public class StatisticsActivity extends AppCompatActivity {

    DatabaseHelper db;

    TextView txtTotal, txtFresh, txtSoon, txtExpired;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_statistics);

        db = new DatabaseHelper(this);

        txtTotal = findViewById(R.id.txtStatsTotal);
        txtFresh = findViewById(R.id.txtFresh);
        txtSoon = findViewById(R.id.txtSoon);
        txtExpired = findViewById(R.id.txtExpired);

        Button btnBack = findViewById(R.id.btnBack);

        btnBack.setOnClickListener(v -> finish());

        updateStatistics();
    }

    private void updateStatistics() {

        txtTotal.setText(String.valueOf(db.getFoodCount()));

        txtFresh.setText(String.valueOf(db.getFreshCount()));

        txtSoon.setText(String.valueOf(db.getExpiringSoonCount()));

        txtExpired.setText(String.valueOf(db.getExpiredCount()));
    }

    @Override
    protected void onResume() {
        super.onResume();

        if (db != null) {
            updateStatistics();
        }
    }
}
