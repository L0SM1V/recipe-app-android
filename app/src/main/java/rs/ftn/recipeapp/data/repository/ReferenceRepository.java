package rs.ftn.recipeapp.data.repository;

import com.google.firebase.firestore.FirebaseFirestore;

import java.util.List;

import rs.ftn.recipeapp.data.model.ReferenceItem;

public class ReferenceRepository {
    private final FirebaseFirestore db = FirebaseFirestore.getInstance();

    public void getAll(String collection, DataCallback<List<ReferenceItem>> callback) {
        db.collection(collection).orderBy("name").get()
                .addOnSuccessListener(s -> callback.onSuccess(s.toObjects(ReferenceItem.class)))
                .addOnFailureListener(callback::onError);
    }
}