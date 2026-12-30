package rs.ftn.recipeapp.data.repository;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import androidx.lifecycle.LiveData;

import java.util.List;
import java.util.function.Consumer;

import rs.ftn.recipeapp.data.local.AppDatabase;
import rs.ftn.recipeapp.data.local.PantryDao;
import rs.ftn.recipeapp.data.local.PantryItem;
import rs.ftn.recipeapp.data.sync.PantrySyncWorker;
import rs.ftn.recipeapp.notification.ExpiryWorker;

/** Ekran radi samo sa lokalnom bazom, a na Firestore salje PantrySyncWorker. */
public class PantryRepository {
    private final Context context;
    private final PantryDao dao;
    private final Handler main = new Handler(Looper.getMainLooper());

    public PantryRepository(Context context) {
        this.context = context.getApplicationContext();
        dao = AppDatabase.get(context).pantry();
    }

    public LiveData<List<PantryItem>> observe(String userId) {
        return dao.observe(userId);
    }

    public void findByBarcode(String userId, String barcode, Consumer<PantryItem> result) {
        AppDatabase.IO.execute(() -> {
            PantryItem item = dao.findByBarcode(userId, barcode);
            main.post(() -> result.accept(item));
        });
    }

    public void save(PantryItem item) {
        item.synced = false;
        item.updatedAt = System.currentTimeMillis();
        AppDatabase.IO.execute(() -> {
            dao.save(item);
            PantrySyncWorker.enqueue(context);
            if (item.expiryDate != null) ExpiryWorker.checkNow(context);
        });
    }

    public void delete(PantryItem item) {
        AppDatabase.IO.execute(() -> {
            dao.markDeleted(item.userId, item.id, System.currentTimeMillis());
            PantrySyncWorker.enqueue(context);
        });
    }

    public void start() {
        PantrySyncWorker.enqueue(context);
        ExpiryWorker.schedule(context);
    }
}
