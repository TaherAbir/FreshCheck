package com.example.freshcheck;

import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;
import android.app.AlertDialog;

import androidx.appcompat.app.AppCompatActivity;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Locale;

public class FoodListActivity extends AppCompatActivity {

    DatabaseHelper databaseHelper;

    ListView listFoods;
    TextView txtEmpty;

    ArrayList<Food> foods;
    ArrayList<String> displayFoods;

    ArrayAdapter<String> adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_food_list);

        databaseHelper = new DatabaseHelper(this);

        listFoods = findViewById(R.id.listFoods);
        txtEmpty = findViewById(R.id.txtEmpty);

        Button btnBack = findViewById(R.id.btnBack);

        btnBack.setOnClickListener(v -> finish());

        listFoods.setOnItemClickListener((parent, view, position, id) -> {

            Food food = foods.get(position);

            new AlertDialog.Builder(this)
                    .setTitle("Supprimer l'aliment ?")
                    .setMessage("Voulez-vous supprimer "
                            + food.getName() + " ?")
                    .setPositiveButton("Supprimer", (dialog, which) -> {

                        boolean deleted =
                                databaseHelper.deleteFood(food.getId());

                        if (deleted) {
                            Toast.makeText(this,
                                    "Aliment supprimé",
                                    Toast.LENGTH_SHORT).show();

                            loadFoods();
                        }

                    })
                    .setNegativeButton("Annuler", null)
                    .show();
        });

        loadFoods();
    }

    private void loadFoods() {

        foods = databaseHelper.getAllFoods();

        displayFoods = new ArrayList<>();

        SimpleDateFormat sdf =
                new SimpleDateFormat("yyyy-MM-dd", Locale.US);

        String today = sdf.format(new Date());

        for (Food food : foods) {

            String status;

            if (food.getExpiryDate().compareTo(today) < 0) {
                status = "🔴 Expiré";
            } else if (food.getExpiryDate().equals(today)) {
                status = "🟠 Expire aujourd'hui";
            } else {
                status = "🟢 Frais";
            }

            String item =
                    "🍎 " + food.getName() +
                            "\nCatégorie : " + food.getCategory() +
                            "\nQuantité : " + food.getQuantity() +
                            "\nExpiration : " + food.getExpiryDate() +
                            "\n" + status +
                            "\n(Toucher pour supprimer)";

            displayFoods.add(item);
        }

        adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_list_item_1,
                displayFoods
        );

        listFoods.setAdapter(adapter);

        if (foods.isEmpty()) {
            txtEmpty.setVisibility(View.VISIBLE);
            listFoods.setVisibility(View.GONE);
        } else {
            txtEmpty.setVisibility(View.GONE);
            listFoods.setVisibility(View.VISIBLE);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();

        if (databaseHelper != null) {
            loadFoods();
        }
    }
}
