package rs.ftn.recipeapp.data.repository;

import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.QuerySnapshot;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import rs.ftn.recipeapp.data.model.ReferenceItem;

public class ReferenceRepository {
    private final FirebaseFirestore db = FirebaseFirestore.getInstance();

    public void getAll(String collection, DataCallback<List<ReferenceItem>> callback) {
        db.collection(collection).orderBy("name").get()
                .addOnSuccessListener(s -> callback.onSuccess(s.toObjects(ReferenceItem.class)))
                .addOnFailureListener(callback::onError);
    }

    public ListenerRegistration listen(String collection, DataCallback<List<ReferenceItem>> callback) {
        return db.collection(collection).addSnapshotListener((snapshot, error) -> {
            if (error != null) callback.onError(error);
            else if (snapshot != null) callback.onSuccess(snapshot.toObjects(ReferenceItem.class));
        });
    }

    public void add(String collection, String name, DataCallback<Void> callback) {
        Map<String, Object> data = new HashMap<>();
        data.put("name", name);
        db.collection(collection).add(data).addOnFailureListener(callback::onError);
    }

    public void rename(String collection, String id, String name, DataCallback<Void> callback) {
        db.collection(collection).document(id).update("name", name)
                .addOnFailureListener(callback::onError);
    }


    public void deleteIfUnused(String collection, String id, DataCallback<Boolean> callback) {
        List<Task<QuerySnapshot>> checks = new ArrayList<>();
        switch (collection) {
            case Collections.MEAL_TYPES:
                checks.add(equalsQuery(Collections.RECIPES, "mealTypeId", id));
                break;
            case Collections.DISH_TYPES:
                checks.add(equalsQuery(Collections.RECIPES, "dishTypeId", id));
                break;
            case Collections.DIET_TYPES:
                checks.add(containsQuery(Collections.RECIPES, "dietTypeIds", id));
                break;
            case Collections.CATEGORIES:
                checks.add(equalsQuery(Collections.INGREDIENTS, "categoryId", id));
                break;
            case Collections.ALLERGENS:
                checks.add(containsQuery(Collections.INGREDIENTS, "allergenIds", id));
                checks.add(containsQuery(Collections.RECIPES, "allergenIds", id));
                break;
            default:
                callback.onError(new IllegalArgumentException(collection));
                return;
        }
        Tasks.<QuerySnapshot>whenAllSuccess(checks)
                .addOnSuccessListener(results -> {
                    for (QuerySnapshot result : results) {
                        if (!result.isEmpty()) {
                            callback.onSuccess(false);
                            return;
                        }
                    }
                    db.collection(collection).document(id).delete()
                            .addOnFailureListener(callback::onError);
                    callback.onSuccess(true);
                })
                .addOnFailureListener(callback::onError);
    }

    private Task<QuerySnapshot> equalsQuery(String collection, String field, String value) {
        return db.collection(collection).whereEqualTo(field, value).limit(1).get();
    }

    private Task<QuerySnapshot> containsQuery(String collection, String field, String value) {
        return db.collection(collection).whereArrayContains(field, value).limit(1).get();
    }
}