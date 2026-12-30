package rs.ftn.recipeapp.notification;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.work.Data;
import androidx.work.ExistingWorkPolicy;
import androidx.work.OneTimeWorkRequest;
import androidx.work.WorkManager;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import java.util.concurrent.TimeUnit;

import rs.ftn.recipeapp.R;
import rs.ftn.recipeapp.data.model.AppNotification;
import rs.ftn.recipeapp.data.model.ShoppingList;
import rs.ftn.recipeapp.data.repository.NotificationRepository;
import rs.ftn.recipeapp.domain.SessionManager;

public class ShoppingReminderWorker extends Worker {
    private static final String NAME = "shopping-reminder-";
    private static final String USER_ID = "userId";
    private static final String LIST_ID = "listId";
    private static final String LIST_NAME = "listName";

    public ShoppingReminderWorker(@NonNull Context context, @NonNull WorkerParameters params) {
        super(context, params);
    }

    public static void schedule(Context context, String userId, ShoppingList list) {
        long delay = list.shoppingAt.getTime() - System.currentTimeMillis();
        if (delay <= 0) return;
        Data data = new Data.Builder().putString(USER_ID, userId)
                .putString(LIST_ID, list.id).putString(LIST_NAME, list.name).build();
        WorkManager.getInstance(context).enqueueUniqueWork(NAME + list.id,
                ExistingWorkPolicy.REPLACE,
                new OneTimeWorkRequest.Builder(ShoppingReminderWorker.class)
                        .setInitialDelay(delay, TimeUnit.MILLISECONDS)
                        .setInputData(data).build());
    }

    public static void cancel(Context context, String listId) {
        WorkManager.getInstance(context).cancelUniqueWork(NAME + listId);
    }

    @NonNull
    @Override
    public Result doWork() {
        Context context = getApplicationContext();
        String userId = getInputData().getString(USER_ID);
        String listId = getInputData().getString(LIST_ID);
        // u medjuvremenu se mogao prijaviti drugi korisnik
        if (userId == null || !userId.equals(SessionManager.getUserId(context))) {
            return Result.success();
        }
        String title = context.getString(R.string.shopping_reminder_title);
        String message = context.getString(R.string.shopping_reminder_message,
                getInputData().getString(LIST_NAME));
        SystemNotifier.show(context, (NAME + listId).hashCode(), title, message);
        new NotificationRepository().saveDelivered(userId, AppNotification.SHOPPING_REMINDER,
                title, message, listId);
        return Result.success();
    }
}
