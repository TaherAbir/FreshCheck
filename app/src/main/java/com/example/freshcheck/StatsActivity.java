package com.example.freshcheck;

import android.os.Bundle;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

public class StatsActivity extends AppCompatActivity {

    private TextView txtTotalStats;
    private TextView txtExpiredStats;
    private TextView txtExpiringStats;
    private TextView txtFreshStats;

    private DatabaseHelper databaseHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_stats);

        databaseHelper = new DatabaseHelper(this);

        txtTotalStats = findViewById(R.id.txtTotalStats);
        txtExpiredStats = findViewById(R.id.txtExpiredStats);
        txtExpiringStats = findViewById(R.id.txtExpiringStats);
        txtFreshStats = findViewById(R.id.txtFreshStats);

        updateStats();
    }

    private void updateStats() {

        txtTotalStats.setText(
                String.valueOf(databaseHelper.getFoodCount())
        );

        txtExpiredStats.setText(
                String.valueOf(databaseHelper.getExpiredCount())
        );

        txtExpiringStats.setText(
                String.valueOf(databaseHelper.getExpiringSoonCount())
        );

        txtFreshStats.setText(
                String.valueOf(databaseHelper.getFreshCount())
        );
    }

    @Override
    protected void onResume() {
        super.onResume();

        if (databaseHelper != null && txtTotalStats != null) {
            updateStats();
        }
    }
}
