package rs.ftn.recipeapp.data.repository;

import android.content.Context;

import androidx.lifecycle.LiveData;

import java.util.List;

import rs.ftn.recipeapp.data.local.AppDatabase;
import rs.ftn.recipeapp.data.local.PantryDao;
import rs.ftn.recipeapp.data.local.PantryItem;
import rs.ftn.recipeapp.data.sync.PantrySyncWorker;
import rs.ftn.recipeapp.notification.ExpiryWorker;

/** Ekran radi samo sa lokalnom bazom, a na Firestore salje PantrySyncWorker. */
public class PantryRepository {
    private final Context context;
    private final PantryDao dao;

    public PantryRepository(Context context) {
        this.context = context.getApplicationContext();
        dao = AppDatabase.get(context).pantry();
    }

    public LiveData<List<PantryItem>> observe(String userId) {
        return dao.observe(userId);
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
