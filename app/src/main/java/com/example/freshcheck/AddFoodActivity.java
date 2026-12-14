
package com.example.freshcheck;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.mlkit.vision.codescanner.GmsBarcodeScanner;
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class AddFoodActivity extends AppCompatActivity {

    private EditText edtName;
    private EditText edtQuantity;
    private Spinner spCategory;
    private Button btnDate;
    private Button btnScanBarcode;
    private Button btnSave;
    private Button btnCancel;

    private DatabaseHelper databaseHelper;

    // Format utilisé pour enregistrer la date
    private String selectedDate = "";

    private final String[] categories = {
            "Fruits",
            "Légumes",
            "Produits laitiers",
            "Viandes",
            "Boissons",
            "Autres"
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_food);

        // Relier les vues du XML
        edtName = findViewById(R.id.edtName);
        edtQuantity = findViewById(R.id.edtQuantity);
        spCategory = findViewById(R.id.spCategory);
        btnDate = findViewById(R.id.btnDate);
        btnScanBarcode = findViewById(R.id.btnScanBarcode);
        btnSave = findViewById(R.id.btnSave);
        btnCancel = findViewById(R.id.btnCancel);

        databaseHelper = new DatabaseHelper(this);

        // Créer la liste des catégories directement en Java
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                categories
        );

        adapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
        );

        spCategory.setAdapter(adapter);
        spCategory.setSelection(5);

        // Quantité initiale
        edtQuantity.setText("1");

        // Texte initial du bouton de date
        btnDate.setText("Choisir la date d'expiration");

        // Ouvrir le calendrier
        btnDate.setOnClickListener(v -> chooseDate());

        // Scanner le code-barres
        btnScanBarcode.setOnClickListener(v -> scanBarcode());

        // Enregistrer
        btnSave.setOnClickListener(v -> saveFood());

        // Annuler
        btnCancel.setOnClickListener(v -> finish());
    }

    // --------------------------------------------------
    // SCANNER LE CODE-BARRES
    // --------------------------------------------------

    private void scanBarcode() {
        GmsBarcodeScanner scanner =
                GmsBarcodeScanning.getClient(this);

        scanner.startScan()
                .addOnSuccessListener(barcode -> {
                    String code = barcode.getRawValue();

                    if (code != null && !code.trim().isEmpty()) {
                        rechercherProduit(code.trim());
                    } else {
                        afficherMessage("Code-barres invalide.");
                    }
                })
                .addOnCanceledListener(() ->
                        afficherMessage("Scan annulé.")
                )
                .addOnFailureListener(e ->
                        afficherMessage(
                                "Erreur du scanner : " + e.getMessage()
                        )
                );
    }

    // --------------------------------------------------
    // RECHERCHER LE PRODUIT SUR OPEN FOOD FACTS
    // --------------------------------------------------

    private void rechercherProduit(String code) {
        new Thread(() -> {
            HttpURLConnection connection = null;

            try {
                URL url = new URL(
                        "https://world.openfoodfacts.org/api/v2/product/"
                                + code
                                + ".json?fields=product_name,product_name_fr,categories,categories_tags"
                );

                connection = (HttpURLConnection) url.openConnection();
                connection.setRequestMethod("GET");
                connection.setConnectTimeout(15000);
                connection.setReadTimeout(15000);
                connection.setRequestProperty(
                        "User-Agent",
                        "FreshCheck Android App"
                );

                int responseCode = connection.getResponseCode();

                if (responseCode != HttpURLConnection.HTTP_OK) {
                    afficherMessage(
                            "Impossible de rechercher le produit."
                    );
                    return;
                }

                StringBuilder result = new StringBuilder();

                try (InputStream input =
                             connection.getInputStream();
                     BufferedReader reader = new BufferedReader(
                             new InputStreamReader(input))) {

                    String line;

                    while ((line = reader.readLine()) != null) {
                        result.append(line);
                    }
                }

                JSONObject json =
                        new JSONObject(result.toString());

                if (json.optInt("status", 0) != 1) {
                    afficherMessage(
                            "Produit introuvable dans Open Food Facts."
                    );
                    return;
                }

                JSONObject product = json.optJSONObject("product");

                if (product == null) {
                    afficherMessage(
                            "Informations du produit indisponibles."
                    );
                    return;
                }

                String name = product.optString(
                        "product_name_fr", ""
                ).trim();

                if (name.isEmpty()) {
                    name = product.optString(
                            "product_name", ""
                    ).trim();
                }

                String productCategories =
                        product.optString("categories", "");

                JSONArray tags =
                        product.optJSONArray("categories_tags");

                if (tags != null) {
                    for (int i = 0; i < tags.length(); i++) {
                        productCategories += " "
                                + tags.optString(i, "");
                    }
                }

                // Le nom aide aussi à reconnaître certaines catégories
                String textePourCategorie =
                        productCategories + " " + name;

                final String finalName = name;
                final int categoryIndex =
                        trouverCategorie(textePourCategorie);

                runOnUiThread(() -> {
                    if (!finalName.isEmpty()) {
                        edtName.setText(finalName);
                    }

                    // La liste est créée en Java :
                    // l'index correspond à la catégorie détectée.
                    spCategory.setSelection(categoryIndex);

                    if (finalName.isEmpty()) {
                        Toast.makeText(
                                AddFoodActivity.this,
                                "Produit trouvé, mais son nom est indisponible.",
                                Toast.LENGTH_LONG
                        ).show();
                    } else {
                        Toast.makeText(
                                AddFoodActivity.this,
                                "Produit trouvé : " + finalName,
                                Toast.LENGTH_SHORT
                        ).show();
                    }
                });

            } catch (Exception e) {
                afficherMessage(
                        "Erreur Internet. Vérifie ta connexion."
                );
            } finally {
                if (connection != null) {
                    connection.disconnect();
                }
            }
        }).start();
    }

    // --------------------------------------------------
    // RECONNAÎTRE LA CATÉGORIE
    // --------------------------------------------------

    private String normaliser(String texte) {
        if (texte == null) {
            return "";
        }

        return Normalizer.normalize(
                        texte.toLowerCase(Locale.ROOT),
                        Normalizer.Form.NFD
                )
                .replaceAll("\\p{M}", "");
    }

    private int trouverCategorie(String texteCategorie) {
        String texte = normaliser(texteCategorie);

        // Fruits
        if (texte.contains("fruit")
                || texte.contains("apple")
                || texte.contains("banana")
                || texte.contains("orange")
                || texte.contains("pomme")
                || texte.contains("banane")) {
            return 0;
        }

        // Légumes
        if (texte.contains("vegetable")
                || texte.contains("legume")
                || texte.contains("carrot")
                || texte.contains("tomato")
                || texte.contains("laitue")
                || texte.contains("carotte")) {
            return 1;
        }

        // Produits laitiers
        if (texte.contains("dairy")
                || texte.contains("milk")
                || texte.contains("cheese")
                || texte.contains("yogurt")
                || texte.contains("yoghurt")
                || texte.contains("lait")
                || texte.contains("fromage")
                || texte.contains("yaourt")) {
            return 2;
        }

        // Viandes
        if (texte.contains("meat")
                || texte.contains("poultry")
                || texte.contains("beef")
                || texte.contains("chicken")
                || texte.contains("pork")
                || texte.contains("viande")
                || texte.contains("poulet")
                || texte.contains("boeuf")) {
            return 3;
        }

        // Boissons
        if (texte.contains("beverage")
                || texte.contains("drink")
                || texte.contains("boisson")
                || texte.contains("water")
                || texte.contains("juice")
                || texte.contains("soda")
                || texte.contains("eau")
                || texte.contains("jus")) {
            return 4;
        }

        // Catégorie par défaut
        return 5;
    }

    // --------------------------------------------------
    // CHOISIR LA DATE D'EXPIRATION
    // --------------------------------------------------

    private void chooseDate() {
        Calendar calendar = Calendar.getInstance();

        int year = calendar.get(Calendar.YEAR);
        int month = calendar.get(Calendar.MONTH);
        int day = calendar.get(Calendar.DAY_OF_MONTH);

        DatePickerDialog datePicker = new DatePickerDialog(
                this,
                (view, selectedYear, selectedMonth, selectedDay) -> {

                    // Enregistrer la date choisie
                    selectedDate = String.format(
                            Locale.US,
                            "%04d-%02d-%02d",
                            selectedYear,
                            selectedMonth + 1,
                            selectedDay
                    );

                    // Afficher immédiatement la date sur le bouton
                    String dateAffichee = String.format(
                            Locale.getDefault(),
                            "%02d/%02d/%04d",
                            selectedDay,
                            selectedMonth + 1,
                            selectedYear
                    );

                    btnDate.setText(dateAffichee);

                    Toast.makeText(
                            AddFoodActivity.this,
                            "Date sélectionnée : " + dateAffichee,
                            Toast.LENGTH_SHORT
                    ).show();
                },
                year,
                month,
                day
        );

        datePicker.getDatePicker().setMinDate(
                System.currentTimeMillis() - 1000
        );

        datePicker.show();
    }

    // --------------------------------------------------
    // ENREGISTRER L'ALIMENT
    // --------------------------------------------------

    private void saveFood() {
        String name = edtName.getText().toString().trim();
        String quantityText =
                edtQuantity.getText().toString().trim();

        if (name.isEmpty()) {
            edtName.setError("Saisis le nom de l'aliment.");
            edtName.requestFocus();
            return;
        }

        if (quantityText.isEmpty()) {
            edtQuantity.setError("Saisis la quantité.");
            edtQuantity.requestFocus();
            return;
        }

        int quantity;

        try {
            quantity = Integer.parseInt(quantityText);

            if (quantity <= 0) {
                edtQuantity.setError(
                        "La quantité doit être supérieure à zéro."
                );
                edtQuantity.requestFocus();
                return;
            }
        } catch (NumberFormatException e) {
            edtQuantity.setError("Quantité invalide.");
            edtQuantity.requestFocus();
            return;
        }

        if (spCategory.getSelectedItem() == null) {
            afficherMessage("Choisis une catégorie.");
            return;
        }

        if (selectedDate.isEmpty()) {
            afficherMessage(
                    "Choisis la date d'expiration dans le calendrier."
            );
            return;
        }

        String category =
                spCategory.getSelectedItem().toString();

        try {
            boolean success = databaseHelper.addFood(
                    name,
                    category,
                    quantity,
                    selectedDate
            );

            if (success) {
                Toast.makeText(
                        this,
                        "Aliment enregistré avec succès !",
                        Toast.LENGTH_LONG
                ).show();

                setResult(RESULT_OK);
                finish();

            } else {
                afficherMessage(
                        "Échec de l'enregistrement de l'aliment."
                );
            }

        } catch (Exception e) {
            afficherMessage(
                    "Erreur d'enregistrement : " + e.getMessage()
            );
        }
    }

    private void afficherMessage(String message) {
        runOnUiThread(() ->
                Toast.makeText(
                        AddFoodActivity.this,
                        message,
                        Toast.LENGTH_LONG
                ).show()
        );
    }
}
