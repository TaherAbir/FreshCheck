package com.example.freshcheck;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "FreshCheck.db";
    private static final int DATABASE_VERSION = 1;

    private static final String TABLE_FOOD = "foods";

    public DatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {

        String query = "CREATE TABLE " + TABLE_FOOD + " (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "name TEXT NOT NULL, " +
                "category TEXT, " +
                "quantity INTEGER, " +
                "expiry_date TEXT)";

        db.execSQL(query);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db,
                          int oldVersion, int newVersion) {

        // Préserver les données existantes.
        // Ajouter ici les migrations nécessaires
        // lorsque la structure de la base évoluera.
    }

    // Ajouter un aliment
    public boolean addFood(String name, String category,
                           int quantity, String expiryDate) {

        SQLiteDatabase db = getWritableDatabase();

        ContentValues values = new ContentValues();
        values.put("name", name);
        values.put("category", category);
        values.put("quantity", quantity);
        values.put("expiry_date", expiryDate);

        long result = db.insert(TABLE_FOOD, null, values);

        return result != -1;
    }

    // Récupérer tous les aliments
    public ArrayList<Food> getAllFoods() {

        ArrayList<Food> foods = new ArrayList<>();

        SQLiteDatabase db = getReadableDatabase();

        Cursor cursor = db.rawQuery(
                "SELECT * FROM " + TABLE_FOOD +
                        " ORDER BY expiry_date ASC", null);

        try {
            if (cursor.moveToFirst()) {
                do {
                    Food food = new Food(
                            cursor.getInt(0),
                            cursor.getString(1),
                            cursor.getString(2),
                            cursor.getInt(3),
                            cursor.getString(4)
                    );

                    foods.add(food);

                } while (cursor.moveToNext());
            }
        } finally {
            cursor.close();
        }

        return foods;
    }

    // Supprimer un aliment
    public boolean deleteFood(int id) {

        SQLiteDatabase db = getWritableDatabase();

        int result = db.delete(
                TABLE_FOOD,
                "id = ?",
                new String[]{String.valueOf(id)}
        );

        return result > 0;
    }

    // Compter tous les aliments
    public int getFoodCount() {

        return getCount(
                "SELECT COUNT(*) FROM " + TABLE_FOOD,
                null
        );
    }

    // Compter les aliments périmés
    public int getExpiredCount() {

        String today = getToday();

        return getCount(
                "SELECT COUNT(*) FROM " + TABLE_FOOD +
                        " WHERE expiry_date < ?",
                new String[]{today}
        );
    }

    // Compter les aliments qui expirent dans 3 jours
    public int getExpiringSoonCount() {

        Calendar calendar = Calendar.getInstance();

        String today = getToday();

        calendar.add(Calendar.DAY_OF_YEAR, 3);

        String futureDate = new SimpleDateFormat(
                "yyyy-MM-dd",
                Locale.US
        ).format(calendar.getTime());

        return getCount(
                "SELECT COUNT(*) FROM " + TABLE_FOOD +
                        " WHERE expiry_date >= ? AND expiry_date <= ?",
                new String[]{today, futureDate}
        );
    }

    // Compter les aliments encore frais
    public int getFreshCount() {

        return getFoodCount()
                - getExpiredCount()
                - getExpiringSoonCount();
    }

    // Méthode commune pour compter
    private int getCount(String query, String[] args) {

        SQLiteDatabase db = getReadableDatabase();

        try (Cursor cursor = db.rawQuery(query, args)) {

            if (cursor.moveToFirst()) {
                return cursor.getInt(0);
            }

            return 0;
        }
    }

    // Obtenir la date du jour
    private String getToday() {

        return new SimpleDateFormat(
                "yyyy-MM-dd",
                Locale.US
        ).format(new Date());
    }
}
