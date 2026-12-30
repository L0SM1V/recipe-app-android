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
import rs.ftn.recipeapp.data.repository.DataCallback;
import rs.ftn.recipeapp.data.repository.PantryRepository;
import rs.ftn.recipeapp.data.repository.SuggestionRepository;
import rs.ftn.recipeapp.domain.PantryRules;

public class PantryViewModel extends AndroidViewModel {
    private final PantryRepository repository;
    private final MutableLiveData<List<Ingredient>> ingredients = new MutableLiveData<>(new ArrayList<>());
    private final MutableLiveData<Integer> message = new MutableLiveData<>();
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
        new SuggestionRepository().getIngredients(new DataCallback<List<Ingredient>>() {
            @Override
            public void onSuccess(List<Ingredient> data) { ingredients.setValue(data); }

            @Override
            public void onError(Exception e) {
                Log.e("Pantry", "Load ingredients failed", e);
                message.setValue(R.string.error_generic);
            }
        });
    }

    public LiveData<List<PantryItem>> getItems() { return items; }

    public LiveData<List<Ingredient>> getIngredients() { return ingredients; }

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
            item.expiryNotified = old.expiryNotified && Objects.equals(old.expiryDate, expiryDate);
        }
        repository.save(item);
        return true;
    }

    public void delete(PantryItem item) {
        repository.delete(item);
    }
}
