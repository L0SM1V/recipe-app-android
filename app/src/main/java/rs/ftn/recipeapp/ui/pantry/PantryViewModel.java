package rs.ftn.recipeapp.ui.pantry;

import android.app.Application;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

import rs.ftn.recipeapp.R;
import rs.ftn.recipeapp.data.local.PantryItem;
import rs.ftn.recipeapp.data.model.Ingredient;
import rs.ftn.recipeapp.data.model.Product;
import rs.ftn.recipeapp.data.model.ReferenceItem;
import rs.ftn.recipeapp.data.repository.Collections;
import rs.ftn.recipeapp.data.repository.DataCallback;
import rs.ftn.recipeapp.data.repository.PantryRepository;
import rs.ftn.recipeapp.data.repository.ProductRepository;
import rs.ftn.recipeapp.data.repository.ReferenceRepository;
import rs.ftn.recipeapp.data.repository.SuggestionRepository;
import rs.ftn.recipeapp.domain.PantryRules;

public class PantryViewModel extends AndroidViewModel {
    private final PantryRepository repository;
    private final ProductRepository products = new ProductRepository();
    private final MutableLiveData<List<Ingredient>> ingredients = new MutableLiveData<>(new ArrayList<>());
    private final MutableLiveData<Integer> message = new MutableLiveData<>();
    private final MutableLiveData<Product> scanned = new MutableLiveData<>();
    private final MutableLiveData<PantryItem> existing = new MutableLiveData<>();
    private List<ReferenceItem> categories = new ArrayList<>();
    private LiveData<List<PantryItem>> items;
    private String userId;

    public PantryViewModel(@NonNull Application application) {
        super(application);
        repository = new PantryRepository(application);
    }

    public void start(String userId) {
        if (items != null) return;
        this.userId = userId;
        items = repository.observe(userId);
        repository.start();
        new SuggestionRepository().getIngredients(callback(ingredients::setValue));
        new ReferenceRepository().getAll(Collections.CATEGORIES,
                callback(data -> categories = data));
    }

    public LiveData<List<PantryItem>> getItems() { return items; }

    public LiveData<List<Ingredient>> getIngredients() { return ingredients; }

    public List<ReferenceItem> getCategories() { return categories; }

    public LiveData<Product> getScanned() { return scanned; }

    public LiveData<PantryItem> getExisting() { return existing; }

    public void scanShown() {
        scanned.setValue(null);
        existing.setValue(null);
    }

    public LiveData<Integer> getMessage() { return message; }

    public void messageShown() { message.setValue(null); }

    public static String label(Ingredient i) {
        return i.branded && i.brand != null ? i.name + " (" + i.brand + ")" : i.name;
    }

    @Nullable
    public Ingredient find(String label) {
        for (Ingredient i : ingredients.getValue()) {
            if (label(i).equalsIgnoreCase(label.trim())) return i;
        }
        return null;
    }

    /** old == null znaci nova stavka. Vraca true ako je forma ispravna. */
    public boolean save(@Nullable PantryItem old, String ingredientText, String brand,
                        String quantityText, String unit, @Nullable Long expiryDate) {
        PantryItem item = new PantryItem();
        item.userId = userId;
        Ingredient selected = find(ingredientText);
        if (old != null && ingredientText.trim().equals(old.name)) {
            item.ingredientId = old.ingredientId;
            item.name = old.name;
            item.branded = old.branded;
        } else if (selected != null) {
            item.ingredientId = selected.id;
            item.name = selected.name;
            item.branded = selected.branded;
        } else {
            message.setValue(R.string.error_ingredient);
            return false;
        }
        try {
            item.quantity = PantryRules.parseQuantity(quantityText);
        } catch (NumberFormatException e) {
            message.setValue(R.string.error_quantity);
            return false;
        }
        item.unit = item.quantity == null ? null : unit;
        item.brand = brand.trim().isEmpty() ? null : brand.trim();
        item.expiryDate = expiryDate;
        if (old == null) {
            item.id = UUID.randomUUID().toString();
        } else {
            item.id = old.id;
            item.barcode = old.barcode;
            // velicina pakovanja je u staroj jedinici
            if (Objects.equals(old.unit, item.unit)) item.packageQuantity = old.packageQuantity;
            item.expiryNotified = old.expiryNotified && Objects.equals(old.expiryDate, expiryDate);
        }
        repository.save(item);
        return true;
    }

    public void delete(PantryItem item) {
        repository.delete(item);
    }

    /** Vraca true ako je bar-kod ispravan. Rezultat stize u scanned ili existing. */
    public boolean lookup(String text) {
        String barcode = text.trim();
        if (!barcode.matches("\\d{8,14}")) {
            message.setValue(R.string.error_barcode);
            return false;
        }
        repository.findByBarcode(userId, barcode, item -> {
            if (item != null) existing.setValue(item);
            else download(barcode);
        });
        return true;
    }

    private void download(String barcode) {
        message.setValue(R.string.product_searching);
        products.find(barcode, new DataCallback<Product>() {
            @Override
            public void onSuccess(Product product) {
                if (product == null) message.setValue(R.string.product_not_found);
                publish(barcode, product);
            }

            @Override
            public void onError(Exception e) {
                Log.e("Pantry", "Product lookup failed", e);
                message.setValue(R.string.product_lookup_failed);
                publish(barcode, null);
            }
        });
    }

    private void publish(String barcode, @Nullable Product found) {
        Product product = found == null ? new Product() : found;
        product.barcode = barcode;
        Ingredient saved = findByBarcode(barcode);
        if (saved != null) {
            product.name = label(saved);
            product.brand = saved.brand;
        }
        scanned.setValue(product);
    }

    @Nullable
    private Ingredient findByBarcode(String barcode) {
        for (Ingredient i : ingredients.getValue()) {
            if (barcode.equals(i.barcode)) return i;
        }
        return null;
    }

    /** Ako namirnica ne postoji u bazi, dodaje se kao brendirana. */
    public boolean saveProduct(Product product, String nameText, @Nullable String categoryId,
                               String brandText, String packageText, String unit,
                               String piecesText, @Nullable Long expiryDate) {
        String name = nameText.trim();
        if (name.isEmpty()) {
            message.setValue(R.string.error_name_empty);
            return false;
        }
        Double packageQuantity = parsePackage(packageText);
        Integer pieces = parsePieces(piecesText);
        if (packageQuantity == null || pieces == null) return false;

        String brand = brandText.trim().isEmpty() ? null : brandText.trim();
        Ingredient ingredient = find(name);
        if (ingredient == null) ingredient = findByBarcode(product.barcode);
        if (ingredient == null) {
            if (categoryId == null) {
                message.setValue(R.string.error_generic);
                return false;
            }
            ingredient = new Ingredient();
            ingredient.id = "barcode-" + product.barcode;
            ingredient.name = name;
            ingredient.categoryId = categoryId;
            ingredient.unit = unit;
            ingredient.branded = true;
            ingredient.brand = brand;
            ingredient.barcode = product.barcode;
            ingredient.allergenIds = product.allergenIds;
            products.saveIngredient(ingredient);
            List<Ingredient> updated = new ArrayList<>(ingredients.getValue());
            updated.add(ingredient);
            ingredients.setValue(updated);
        }

        PantryItem item = new PantryItem();
        item.userId = userId;
        item.id = UUID.randomUUID().toString();
        item.ingredientId = ingredient.id;
        item.name = ingredient.name;
        item.branded = ingredient.branded;
        item.brand = brand;
        item.barcode = product.barcode;
        item.packageQuantity = packageQuantity;
        item.quantity = packageQuantity * pieces;
        item.unit = unit;
        item.expiryDate = expiryDate;
        repository.save(item);
        return true;
    }

    public boolean increase(PantryItem item, String packageText, String unit, String piecesText) {
        Double packageQuantity = parsePackage(packageText);
        Integer pieces = parsePieces(piecesText);
        if (packageQuantity == null || pieces == null) return false;
        item.packageQuantity = packageQuantity;
        item.quantity = (item.quantity == null ? 0 : item.quantity) + packageQuantity * pieces;
        item.unit = unit;
        repository.save(item);
        return true;
    }

    @Nullable
    private Double parsePackage(String text) {
        Double value = null;
        try {
            value = PantryRules.parseQuantity(text);
        } catch (NumberFormatException e) {
            Log.w("Pantry", "Invalid quantity: " + text);
        }
        if (value == null) message.setValue(R.string.error_quantity);
        return value;
    }

    @Nullable
    private Integer parsePieces(String text) {
        if (text.matches("0*[1-9]\\d{0,2}")) return Integer.parseInt(text);
        message.setValue(R.string.error_pieces);
        return null;
    }

    private interface Success<T> {
        void accept(T data);
    }

    private <T> DataCallback<T> callback(Success<T> success) {
        return new DataCallback<T>() {
            @Override
            public void onSuccess(T data) { success.accept(data); }

            @Override
            public void onError(Exception e) {
                Log.e("Pantry", "Load failed", e);
                message.setValue(R.string.error_generic);
            }
        };
    }
}
