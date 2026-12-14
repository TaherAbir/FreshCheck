package com.example.freshcheck;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public class ExpirationWorker extends Worker {

    private DatabaseHelper databaseHelper;

    public ExpirationWorker(
            @NonNull Context context,
            @NonNull WorkerParameters params) {

        super(context, params);
    }

    @NonNull
    @Override
    public Result doWork() {

        Context context = getApplicationContext();

        // Vérifier la permission Android 13+
        if (Build.VERSION.SDK_INT >= 33) {

            if (ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED) {

                return Result.success();
            }
        }

        databaseHelper = new DatabaseHelper(context);

        ArrayList<Food> foods = databaseHelper.getAllFoods();

        SimpleDateFormat sdf =
                new SimpleDateFormat("yyyy-MM-dd", Locale.US);

        Calendar today = Calendar.getInstance();
        today.set(Calendar.HOUR_OF_DAY, 0);
        today.set(Calendar.MINUTE, 0);
        today.set(Calendar.SECOND, 0);
        today.set(Calendar.MILLISECOND, 0);

        for (Food food : foods) {

            try {

                Date expiryDate = sdf.parse(food.getExpiryDate());

                if (expiryDate == null) {
                    continue;
                }

                Calendar expiry = Calendar.getInstance();
                expiry.setTime(expiryDate);

                long difference = expiry.getTimeInMillis()
                        - today.getTimeInMillis();

                int daysLeft = (int) (
                        difference / (24 * 60 * 60 * 1000)
                );

                String message = null;

                if (daysLeft == 3) {

                    message = food.getName()
                            + " expire dans 3 jours.";

                } else if (daysLeft == 1) {

                    message = food.getName()
                            + " expire demain !";

                } else if (daysLeft == 0) {

                    message = food.getName()
                            + " expire aujourd'hui !";
                }

                if (message != null) {

                    NotificationHelper.showNotification(
                            context,
                            "🌿 FreshCheck - Attention !",
                            message,
                            food.getId()
                    );
                }

            } catch (Exception e) {
                e.printStackTrace();
            }
        }

        return Result.success();
    }
}
