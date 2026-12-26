package rs.ftn.recipeapp.data.repository;

import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class HomeRepository {
    private final FirebaseFirestore db = FirebaseFirestore.getInstance();

    /** Ocjene od zadanog datuma, grupisane po ID-u recepta. */
    public ListenerRegistration listenRatings(Date from,
                                              DataCallback<Map<String, List<Integer>>> callback) {
        // bez where uslova, pa indeks nije potreban; datum se provjerava ovdje
        return db.collectionGroup("ratings")
                .addSnapshotListener((snapshot, error) -> {
                    if (error != null) {
                        callback.onError(error);
                        return;
                    }
                    if (snapshot == null) return;
                    Map<String, List<Integer>> ratings = new HashMap<>();
                    for (DocumentSnapshot doc : snapshot) {
                        DocumentReference recipe = doc.getReference().getParent().getParent();
                        Long value = doc.getLong("value");
                        Date updated = doc.getDate("updatedAt",
                                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE);
                        if (recipe == null || value == null
                                || updated == null || updated.before(from)) continue;
                        ratings.computeIfAbsent(recipe.getId(), key -> new ArrayList<>())
                                .add(value.intValue());
                    }
                    callback.onSuccess(ratings);
                });
    }

    /** ID-jevi recepata, od najskorijeg. from == null znaci bez ogranicenja. */
    public ListenerRegistration listenHistory(String userId, String history, Date from,
                                              DataCallback<List<String>> callback) {
        Query query = db.collection(Collections.USERS).document(userId).collection(history)
                .orderBy("at", Query.Direction.DESCENDING);
        if (from != null) query = query.whereGreaterThanOrEqualTo("at", from);
        return query.addSnapshotListener((snapshot, error) -> {
            if (error != null) {
                callback.onError(error);
                return;
            }
            if (snapshot == null) return;
            List<String> ids = new ArrayList<>();
            for (DocumentSnapshot doc : snapshot) ids.add(doc.getId());
            callback.onSuccess(ids);
        });
    }

    public ListenerRegistration listenPantry(String userId, DataCallback<Set<String>> callback) {
        return db.collection(Collections.USERS).document(userId).collection("pantry")
                .addSnapshotListener((snapshot, error) -> {
                    if (error != null) {
                        callback.onError(error);
                        return;
                    }
                    if (snapshot == null) return;
                    Set<String> ids = new HashSet<>();
                    for (DocumentSnapshot doc : snapshot) {
                        String id = doc.getString("ingredientId");
                        if (id != null) ids.add(id);
                    }
                    callback.onSuccess(ids);
                });
    }
}