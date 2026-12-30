package rs.ftn.recipeapp.data.sync;

import android.content.Context;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.work.Constraints;
import androidx.work.ExistingWorkPolicy;
import androidx.work.NetworkType;
import androidx.work.OneTimeWorkRequest;
import androidx.work.WorkManager;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Source;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import rs.ftn.recipeapp.data.local.AppDatabase;
import rs.ftn.recipeapp.data.local.PantryDao;
import rs.ftn.recipeapp.data.local.PantryItem;
import rs.ftn.recipeapp.data.repository.Collections;
import rs.ftn.recipeapp.domain.SessionManager;

public class PantrySyncWorker extends Worker {
    private static final String NAME = "pantry-sync";
    private final FirebaseFirestore db = FirebaseFirestore.getInstance();
    private final AppDatabase local;
    private final PantryDao dao;

    public PantrySyncWorker(@NonNull Context context, @NonNull WorkerParameters params) {
        super(context, params);
        local = AppDatabase.get(context);
        dao = local.pantry();
    }

    public static void enqueue(Context context) {
        Constraints online = new Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED).build();
        WorkManager.getInstance(context).enqueueUniqueWork(NAME, ExistingWorkPolicy.REPLACE,
                new OneTimeWorkRequest.Builder(PantrySyncWorker.class)
                        .setConstraints(online).build());
    }

    @NonNull
    @Override
    public Result doWork() {
        String userId = SessionManager.getUserId(getApplicationContext());
        if (userId == null) return Result.success();
        CollectionReference remote = db.collection(Collections.USERS).document(userId)
                .collection(Collections.PANTRY);
        // zamijenjeni posao moze jos da radi, pa dva ne smiju istovremeno
        synchronized (PantrySyncWorker.class) {
            try {
                push(userId, remote);
                pull(userId, remote);
                return Result.success();
            } catch (ExecutionException | TimeoutException | InterruptedException e) {
                Log.e("PantrySync", "Sync failed", e);
                return Result.retry();
            }
        }
    }

    private void push(String userId, CollectionReference remote)
            throws ExecutionException, TimeoutException, InterruptedException {
        for (PantryItem item : dao.getUnsynced(userId)) {
            if (item.deleted) {
                await(remote.document(item.id).delete());
                dao.remove(userId, item.id);
            } else {
                await(remote.document(item.id).set(toMap(item)));
                dao.markSynced(userId, item.id, item.updatedAt);
            }
        }
    }

    private void pull(String userId, CollectionReference remote)
            throws ExecutionException, TimeoutException, InterruptedException {
        List<PantryItem> received = new ArrayList<>();
        Map<String, PantryItem> known = byId(dao.getAll(userId));
        for (DocumentSnapshot doc : await(remote.get(Source.SERVER))) {
            PantryItem item = fromDocument(userId, doc);
            if (item.ingredientId == null) continue;
            if (item.name == null) fillName(item, known.get(item.id));
            received.add(item);
        }
        local.runInTransaction(() -> {
            Map<String, PantryItem> current = byId(dao.getAll(userId));
            for (PantryItem item : received) {
                PantryItem old = current.remove(item.id);
                // lokalna izmjena koja jos nije poslata ima prednost
                if (old == null || old.synced) dao.save(item);
            }
            for (PantryItem missing : current.values()) {
                if (missing.synced) dao.remove(userId, missing.id);
            }
        });
    }

    private void fillName(PantryItem item, PantryItem known)
            throws ExecutionException, TimeoutException, InterruptedException {
        if (known != null && item.ingredientId.equals(known.ingredientId)) {
            item.name = known.name;
            item.branded = known.branded;
            return;
        }
        DocumentSnapshot ingredient = await(db.collection(Collections.INGREDIENTS)
                .document(item.ingredientId).get());
        String name = ingredient.getString("name");
        item.name = name == null ? item.ingredientId : name;
        item.branded = Boolean.TRUE.equals(ingredient.getBoolean("branded"));
    }

    private static <T> T await(Task<T> task)
            throws ExecutionException, TimeoutException, InterruptedException {
        return Tasks.await(task, 30, TimeUnit.SECONDS);
    }

    private static Map<String, PantryItem> byId(List<PantryItem> items) {
        Map<String, PantryItem> result = new HashMap<>();
        for (PantryItem item : items) result.put(item.id, item);
        return result;
    }

    private static Map<String, Object> toMap(PantryItem item) {
        Map<String, Object> data = new HashMap<>();
        data.put("ingredientId", item.ingredientId);
        data.put("name", item.name);
        data.put("branded", item.branded);
        data.put("brand", item.brand);
        data.put("quantity", item.quantity);
        data.put("unit", item.unit);
        data.put("expiryDate", item.expiryDate == null ? null : new Date(item.expiryDate));
        data.put("barcode", item.barcode);
        data.put("packageQuantity", item.packageQuantity);
        data.put("expiryNotified", item.expiryNotified);
        return data;
    }

    private static PantryItem fromDocument(String userId, DocumentSnapshot doc) {
        PantryItem item = new PantryItem();
        item.userId = userId;
        item.id = doc.getId();
        item.ingredientId = doc.getString("ingredientId");
        item.name = doc.getString("name");
        item.branded = Boolean.TRUE.equals(doc.getBoolean("branded"));
        item.brand = doc.getString("brand");
        item.quantity = doc.getDouble("quantity");
        item.unit = doc.getString("unit");
        Date expiry = doc.getDate("expiryDate");
        item.expiryDate = expiry == null ? null : expiry.getTime();
        item.barcode = doc.getString("barcode");
        item.packageQuantity = doc.getDouble("packageQuantity");
        item.expiryNotified = Boolean.TRUE.equals(doc.getBoolean("expiryNotified"));
        item.synced = true;
        return item;
    }
}
