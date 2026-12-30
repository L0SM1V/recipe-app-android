package rs.ftn.recipeapp.notification;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.OneTimeWorkRequest;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import java.util.List;
import java.util.concurrent.TimeUnit;

import rs.ftn.recipeapp.R;
import rs.ftn.recipeapp.data.local.AppDatabase;
import rs.ftn.recipeapp.data.local.PantryDao;
import rs.ftn.recipeapp.data.local.PantryItem;
import rs.ftn.recipeapp.data.model.AppNotification;
import rs.ftn.recipeapp.data.repository.NotificationRepository;
import rs.ftn.recipeapp.data.sync.PantrySyncWorker;
import rs.ftn.recipeapp.domain.PantryRules;
import rs.ftn.recipeapp.domain.SessionManager;

public class ExpiryWorker extends Worker {
    private static final String NAME = "pantry-expiry";

    public ExpiryWorker(@NonNull Context context, @NonNull WorkerParameters params) {
        super(context, params);
    }

    public static void schedule(Context context) {
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                new PeriodicWorkRequest.Builder(ExpiryWorker.class, 1, TimeUnit.DAYS).build());
    }

    public static void checkNow(Context context) {
        WorkManager.getInstance(context)
                .enqueue(new OneTimeWorkRequest.Builder(ExpiryWorker.class).build());
    }

    @NonNull
    @Override
    public Result doWork() {
        Context context = getApplicationContext();
        String userId = SessionManager.getUserId(context);
        if (userId == null) return Result.success();
        synchronized (ExpiryWorker.class) {
            PantryDao dao = AppDatabase.get(context).pantry();
            NotificationRepository notifications = new NotificationRepository();
            long now = System.currentTimeMillis();
            List<PantryItem> items = dao.getExpiring(userId, PantryRules.warningLimit(now));
            for (PantryItem item : items) {
                String title = context.getString(R.string.expiry_title);
                String message = context.getString(PantryRules.isExpired(item.expiryDate, now)
                                ? R.string.expiry_passed : R.string.expiry_soon,
                        item.name, PantryRules.formatDate(item.expiryDate));
                SystemNotifier.show(context, ("expiry" + item.id).hashCode(), title, message);
                notifications.saveDelivered(userId, AppNotification.INGREDIENT_EXPIRY,
                        title, message, item.id);
                dao.markNotified(userId, item.id, now);
            }
            if (!items.isEmpty()) PantrySyncWorker.enqueue(context);
        }
        return Result.success();
    }
}
