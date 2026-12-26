package rs.ftn.recipeapp.data.seed;

import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.WriteBatch;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import rs.ftn.recipeapp.data.model.Rating;
import rs.ftn.recipeapp.data.model.RecipeIngredient;

public final class HomeSeeder {
    private HomeSeeder() {}

    public static void seedIfNeeded() {
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        db.collection("meta").document("homeSeed").get().addOnSuccessListener(marker -> {
            if (marker.exists()) return;
            db.collection("recipes").document("map-5").get().addOnSuccessListener(last -> {
                if (last.exists()) seed(db);
            });
        });
    }

    private static void seed(FirebaseFirestore db) {
        WriteBatch batch = db.batch();
        rate(db, batch, "map-1", 5);
        rate(db, batch, "map-2", 4);
        rate(db, batch, "map-4", 5);
        ingredients(db, batch, "map-1", "flour", "milk", "egg");
        ingredients(db, batch, "map-2", "tomato", "salt");
        DocumentReference user = db.collection("users").document("dev-user");
        for (String id : new String[]{"flour", "milk", "egg", "salt"}) {
            Map<String, Object> item = new HashMap<>();
            item.put("ingredientId", id);
            batch.set(user.collection("pantry").document(id), item);
        }
        batch.set(db.collection("meta").document("homeSeed"),
                Collections.singletonMap("version", 1));
        batch.commit();
    }

    private static void rate(FirebaseFirestore db, WriteBatch batch, String recipeId, int value) {
        Rating rating = new Rating();
        rating.userId = "seed-user";
        rating.value = value;
        batch.set(db.collection("recipes").document(recipeId)
                .collection("ratings").document(rating.userId), rating);
    }

    private static void ingredients(FirebaseFirestore db, WriteBatch batch,
                                    String recipeId, String... ids) {
        List<RecipeIngredient> list = new ArrayList<>();
        for (String id : Arrays.asList(ids)) {
            RecipeIngredient ingredient = new RecipeIngredient();
            ingredient.ingredientId = id;
            list.add(ingredient);
        }
        batch.update(db.collection("recipes").document(recipeId), "ingredients", list);
    }
}