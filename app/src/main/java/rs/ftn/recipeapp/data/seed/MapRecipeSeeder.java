package rs.ftn.recipeapp.data.seed;

import com.google.firebase.firestore.FirebaseFirestore;

import rs.ftn.recipeapp.data.model.GeoPlace;
import rs.ftn.recipeapp.data.model.Recipe;
import rs.ftn.recipeapp.data.repository.Collections;

public final class MapRecipeSeeder {
    private MapRecipeSeeder() {}

    public static void seedIfNeeded() {
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        db.collection(Collections.RECIPES).document("map-1").get().addOnSuccessListener(doc -> {
            if (doc.exists()) return;
            GeoPlace noviSad = place("Srbija", "Vojvodina", "Novi Sad", 45.25, 19.84);
            add(db, "map-1", "Gibanica", "main", "bakery", 60, 4.8,
                    place("Srbija", "Šumadija", "Kragujevac", 44.01, 20.91), noviSad);
            add(db, "map-2", "Riblja čorba", "lunch", "stew", 90, 4.5, noviSad, noviSad);
            add(db, "map-3", "Arancini", "starter", "risotto", 75, 4.2,
                    place("Italija", "Sicilija", "Palermo", 38.12, 13.36), noviSad);
            add(db, "map-4", "Cannoli", "dessert", "cake", 120, 4.9,
                    place("Italija", "Sicilija", "Catania", 37.50, 15.09), noviSad);
            add(db, "map-5", "Ribollita", "dinner", "soup", 100, 0,
                    place("Italija", "Toskana", "Firenca", 43.77, 11.25), noviSad);
        });
    }

    private static GeoPlace place(String country, String region, String city,
                                  double latitude, double longitude) {
        GeoPlace place = new GeoPlace();
        place.country = country;
        place.region = region;
        place.city = city;
        place.latitude = latitude;
        place.longitude = longitude;
        return place;
    }

    private static void add(FirebaseFirestore db, String id, String title, String mealType,
                            String dishType, int minutes, double rating,
                            GeoPlace origin, GeoPlace authorRegion) {
        Recipe recipe = new Recipe();
        recipe.title = title;
        recipe.authorId = "dev-user";
        recipe.authorName = "Test korisnik";
        recipe.mealTypeId = mealType;
        recipe.dishTypeId = dishType;
        recipe.servings = 4;
        recipe.totalTimeMinutes = minutes;
        recipe.ratingAverage = rating;
        recipe.ratingCount = rating > 0 ? 3 : 0;
        recipe.origin = origin;
        recipe.authorRegion = authorRegion;
        db.collection(Collections.RECIPES).document(id).set(recipe);
    }
}