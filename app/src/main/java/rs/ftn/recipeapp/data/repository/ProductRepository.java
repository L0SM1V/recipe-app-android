package rs.ftn.recipeapp.data.repository;

import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import com.google.firebase.firestore.FirebaseFirestore;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import rs.ftn.recipeapp.data.model.Ingredient;
import rs.ftn.recipeapp.data.model.Product;

public class ProductRepository {
    private static final String ADDRESS = "https://world.openfoodfacts.org/api/v2/product/%s.json"
            + "?fields=product_name,product_name_sr,brands,quantity,product_quantity,"
            + "product_quantity_unit,allergens_tags";
    private static final Map<String, String> ALLERGENS = new HashMap<>();

    private static final ExecutorService EXECUTOR = Executors.newSingleThreadExecutor();

    static {
        ALLERGENS.put("en:milk", "milk");
        ALLERGENS.put("en:gluten", "gluten");
        ALLERGENS.put("en:peanuts", "peanut");
        ALLERGENS.put("en:eggs", "egg");
        ALLERGENS.put("en:fish", "fish");
        ALLERGENS.put("en:nuts", "nuts");
        ALLERGENS.put("en:soybeans", "soy");
    }

    private final Handler main = new Handler(Looper.getMainLooper());

    /** Rezultat je null ako proizvod ne postoji u Open Food Facts bazi. */
    public void find(String barcode, DataCallback<Product> callback) {
        EXECUTOR.execute(() -> {
            try {
                Product product = download(barcode);
                main.post(() -> callback.onSuccess(product));
            } catch (IOException | JSONException e) {
                main.post(() -> callback.onError(e));
            }
        });
    }

    public void saveIngredient(Ingredient ingredient) {
        FirebaseFirestore.getInstance().collection(Collections.INGREDIENTS)
                .document(ingredient.id).set(ingredient)
                .addOnFailureListener(e -> Log.e("Products", "Save failed", e));
    }

    private static Product download(String barcode) throws IOException, JSONException {
        HttpURLConnection connection = (HttpURLConnection)
                new URL(String.format(ADDRESS, barcode)).openConnection();
        connection.setRequestProperty("User-Agent", "RecipeApp/1.0 (FTN student project)");
        connection.setConnectTimeout(10000);
        connection.setReadTimeout(10000);
        try {
            int code = connection.getResponseCode();
            if (code == HttpURLConnection.HTTP_NOT_FOUND) return null;
            if (code != HttpURLConnection.HTTP_OK) throw new IOException("HTTP " + code);
            StringBuilder text = new StringBuilder();
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(
                    connection.getInputStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) text.append(line);
            }
            JSONObject product = new JSONObject(text.toString()).optJSONObject("product");
            return product == null ? null : parse(barcode, product);
        } finally {
            connection.disconnect();
        }
    }

    private static Product parse(String barcode, JSONObject json) {
        Product product = new Product();
        product.barcode = barcode;
        product.name = text(json, "product_name_sr");
        if (product.name.isEmpty()) product.name = text(json, "product_name");
        product.brand = text(json, "brands").split(",")[0];
        double quantity = json.optDouble("product_quantity", 0);
        if (quantity > 0) {
            product.quantity = quantity;
            product.unit = text(json, "product_quantity_unit");
            if (product.unit.isEmpty()) {
                String label = text(json, "quantity").toLowerCase(Locale.ROOT);
                product.unit = label.matches(".*\\d\\s*(ml|cl|dl|l)\\b.*") ? "ml" : "g";
            }
        }
        JSONArray tags = json.optJSONArray("allergens_tags");
        for (int i = 0; tags != null && i < tags.length(); i++) {
            String id = ALLERGENS.get(tags.optString(i));
            if (id != null) product.allergenIds.add(id);
        }
        return product;
    }

    private static String text(JSONObject json, String key) {
        return json.isNull(key) ? "" : json.optString(key).trim();
    }
}
