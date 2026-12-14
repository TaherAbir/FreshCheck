package com.example.freshcheck;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

public class FoodReminderWorker extends Worker {

    public FoodReminderWorker(
            @NonNull Context context,
            @NonNull WorkerParameters params) {
        super(context, params);
    }

    @NonNull
    @Override
    public Result doWork() {

        DatabaseHelper databaseHelper =
                new DatabaseHelper(getApplicationContext());

        int expiring =
                databaseHelper.getExpiringSoonCount();

        if (expiring > 0) {

            NotificationHelper.showNotification(
                    getApplicationContext(),
                    "FreshCheck 🌿",
                    expiring + " aliment(s) bientôt périmé(s) !",
                    1002
            );
        }

        return Result.success();
    }
}
