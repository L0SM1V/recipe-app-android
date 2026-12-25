package rs.ftn.recipeapp.data.repository;

import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.List;

import rs.ftn.recipeapp.data.model.Recipe;

public class MapRepository {
    public ListenerRegistration listenRecipes(DataCallback<List<Recipe>> callback) {
        return FirebaseFirestore.getInstance().collection(Collections.RECIPES)
                .addSnapshotListener((snapshot, error) -> {
                    if (error != null) callback.onError(error);
                    else if (snapshot != null) callback.onSuccess(snapshot.toObjects(Recipe.class));
                });
    }
}