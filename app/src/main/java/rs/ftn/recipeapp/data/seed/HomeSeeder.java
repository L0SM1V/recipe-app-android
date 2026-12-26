package rs.ftn.recipeapp.data.seed;

import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.SetOptions;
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
        db.collection("meta").document("homeSeed2").get().addOnSuccessListener(marker -> {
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
        details(db, batch, "map-1", list("vegetarian", "mrsna"), list("gluten", "milk", "egg"),
                "flour:Brašno", "milk:Mleko", "egg:Jaje");
        details(db, batch, "map-2", list("mrsna", "pescatarian"), list(),
                "tomato:Paradajz", "salt:So");
        details(db, batch, "map-3", list("vegetarian"), list("gluten", "milk"),
                "flour:Brašno", "milk:Mleko");
        details(db, batch, "map-4", list("vegetarian"), list("gluten", "milk"),
                "flour:Brašno", "milk:Mleko");
        details(db, batch, "map-5", list("vegan", "posna"), list(),
                "tomato:Paradajz", "salt:So");
        DocumentReference user = db.collection("users").document("dev-user");
        // probni admin, da mu stizu notifikacije o predlozima
        Map<String, Object> admin = new HashMap<>();
        admin.put("username", "dev-user");
        admin.put("role", "ADMIN");
        batch.set(user, admin, SetOptions.merge());
        for (String id : new String[]{"flour", "milk", "egg", "salt"}) {
            Map<String, Object> item = new HashMap<>();
            item.put("ingredientId", id);
            batch.set(user.collection("pantry").document(id), item);
        }
        batch.set(db.collection("meta").document("homeSeed2"),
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

    private static List<String> list(String... values) {
        return Arrays.asList(values);
    }

    private static void details(FirebaseFirestore db, WriteBatch batch, String recipeId,
                                List<String> diets, List<String> allergens, String... items) {
        List<RecipeIngredient> ingredients = new ArrayList<>();
        for (String item : items) {
            String[] parts = item.split(":");
            RecipeIngredient ingredient = new RecipeIngredient();
            ingredient.ingredientId = parts[0];
            ingredient.name = parts[1];
            ingredients.add(ingredient);
        }
        batch.update(db.collection("recipes").document(recipeId), "ingredients", ingredients,
                "dietTypeIds", diets, "allergenIds", allergens);
    }
}
