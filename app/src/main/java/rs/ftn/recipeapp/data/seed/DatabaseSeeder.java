package rs.ftn.recipeapp.data.seed;

import android.util.Log;

import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.WriteBatch;

import java.util.Arrays;
import java.util.Collections;
import java.util.Map;

import rs.ftn.recipeapp.data.model.Ingredient;

public final class DatabaseSeeder {
    private static final String TAG = "Seeder";

    private DatabaseSeeder() {}

    public static void seedIfNeeded() {
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        db.collection("meta").document("seed").get()
                .addOnSuccessListener(doc -> {
                    if (!doc.exists()) seed(db);
                })
                .addOnFailureListener(e -> Log.e(TAG, "Check failed", e));
    }

    private static void seed(FirebaseFirestore db) {
        WriteBatch batch = db.batch();
        add(db, batch, "mealTypes", "breakfast:Doručak", "lunch:Ručak", "dinner:Večera",
                "main:Glavna jela", "starter:Predjela", "salad:Salate", "dessert:Deserti", "drink:Pića");
        add(db, batch, "dishTypes", "soup:Supa", "stew:Čorba", "pasta:Testenina", "pizza:Pica",
                "sandwich:Sendvič", "burger:Burger", "risotto:Rižoto", "meat:Jelo od mesa",
                "fish:Jelo od ribe", "veg:Jelo od povrća", "bakery:Pekarski proizvod",
                "cake:Kolač", "torte:Torta", "pancakes:Palačinke");
        add(db, batch, "dietTypes", "vegetarian:Vegetarijanska", "vegan:Veganska", "posna:Posna",
                "mrsna:Mrsna", "chrono:Hrono", "pescatarian:Pesketarijanska");
        add(db, batch, "ingredientCategories", "vegetables:Povrće", "fruit:Voće", "meat:Meso",
                "fish:Riba", "dairy:Mlečni proizvodi", "grains:Žitarice", "spices:Začini",
                "nuts:Orašasti plodovi", "other:Ostalo");
        add(db, batch, "allergens", "milk:Mleko", "gluten:Gluten", "peanut:Kikiriki",
                "egg:Jaja", "fish:Riba", "nuts:Orašasti plodovi", "soy:Soja");

        ingredient(db, batch, "flour", "Brašno", "grains", "g", "gluten");
        ingredient(db, batch, "milk", "Mleko", "dairy", "ml", "milk");
        ingredient(db, batch, "egg", "Jaje", "other", "kom", "egg");
        ingredient(db, batch, "salt", "So", "spices", "g", null);
        ingredient(db, batch, "pepper", "Biber", "spices", "g", null);
        ingredient(db, batch, "tomato", "Paradajz", "vegetables", "g", null);
        ingredient(db, batch, "chicken", "Piletina", "meat", "g", null);
        ingredient(db, batch, "peanut", "Kikiriki", "nuts", "g", "peanut");

        batch.set(db.collection("meta").document("seed"), Collections.singletonMap("version", 1));
        batch.commit()
                .addOnSuccessListener(v -> Log.d(TAG, "Seed done"))
                .addOnFailureListener(e -> Log.e(TAG, "Seed failed", e));
    }

    private static void add(FirebaseFirestore db, WriteBatch batch, String collection, String... items) {
        for (String item : items) {
            String[] parts = item.split(":");
            Map<String, Object> data = Collections.singletonMap("name", parts[1]);
            batch.set(db.collection(collection).document(parts[0]), data);
        }
    }

    private static void ingredient(FirebaseFirestore db, WriteBatch batch, String id, String name,
                                   String category, String unit, String allergen) {
        Ingredient ingredient = new Ingredient();
        ingredient.name = name;
        ingredient.categoryId = category;
        ingredient.unit = unit;
        ingredient.quantityOptional = category.equals("spices");
        if (allergen != null) ingredient.allergenIds = Arrays.asList(allergen);
        batch.set(db.collection("ingredients").document(id), ingredient);
    }
}