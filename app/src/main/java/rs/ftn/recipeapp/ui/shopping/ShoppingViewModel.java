package rs.ftn.recipeapp.ui.shopping;

import android.app.Application;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.google.firebase.firestore.ListenerRegistration;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import rs.ftn.recipeapp.R;
import rs.ftn.recipeapp.data.model.Ingredient;
import rs.ftn.recipeapp.data.model.ShoppingItem;
import rs.ftn.recipeapp.data.model.ShoppingList;
import rs.ftn.recipeapp.data.repository.DataCallback;
import rs.ftn.recipeapp.data.repository.ShoppingRepository;
import rs.ftn.recipeapp.data.repository.SuggestionRepository;
import rs.ftn.recipeapp.domain.IngredientNames;
import rs.ftn.recipeapp.domain.PantryRules;
import rs.ftn.recipeapp.domain.ShoppingRules;

public class ShoppingViewModel extends AndroidViewModel {
    private final ShoppingRepository repository;
    private final MutableLiveData<List<ShoppingList>> lists = new MutableLiveData<>();
    private final MutableLiveData<List<Ingredient>> ingredients = new MutableLiveData<>(new ArrayList<>());
    private final MutableLiveData<Integer> message = new MutableLiveData<>();
    private ListenerRegistration registration;
    private String userId;
    private int tab = R.id.chip_active;

    public ShoppingViewModel(@NonNull Application application) {
        super(application);
        repository = new ShoppingRepository(application);
    }

    public void start(String userId) {
        if (registration != null) return;
        this.userId = userId;
        registration = repository.listen(userId, callback(lists::setValue));
    }

    public void loadIngredients() {
        new SuggestionRepository().getIngredients(callback(ingredients::setValue));
    }

    public LiveData<List<ShoppingList>> getLists() { return lists; }

    public LiveData<List<Ingredient>> getIngredients() { return ingredients; }

    public LiveData<Integer> getMessage() { return message; }

    public void messageShown() { message.setValue(null); }

    public int getTab() { return tab; }

    public void setTab(int chipId) {
        tab = chipId;
        lists.setValue(lists.getValue());
    }

    /** list.id == null znaci nova lista. Vraca true ako je forma ispravna. */
    public boolean save(ShoppingList list, String name, @Nullable Date shoppingAt,
                        boolean permanent) {
        if (name.trim().isEmpty()) {
            message.setValue(R.string.error_name_empty);
            return false;
        }
        if (shoppingAt != null && !shoppingAt.equals(list.shoppingAt)
                && shoppingAt.before(new Date())) {
            message.setValue(R.string.error_date_past);
            return false;
        }
        if (list.id == null) {
            list.createdAt = new Date();
            message.setValue(R.string.list_created);
        }
        list.name = name.trim();
        list.shoppingAt = shoppingAt;
        list.permanent = permanent;
        update(list);
        return true;
    }

    public boolean addItem(ShoppingList list, String ingredientText, String quantityText,
                           String unit) {
        Ingredient selected = IngredientNames.find(ingredients.getValue(), ingredientText);
        if (selected == null) {
            message.setValue(R.string.error_ingredient);
            return false;
        }
        ShoppingItem item = new ShoppingItem();
        item.ingredientId = selected.id;
        item.name = selected.name;
        item.branded = selected.branded;
        if (!setQuantity(item, quantityText, unit)) return false;
        ShoppingRules.add(list, item);
        update(list);
        return true;
    }

    public boolean editItem(ShoppingList list, ShoppingItem item, String quantityText,
                            String unit) {
        if (!setQuantity(item, quantityText, unit)) return false;
        update(list);
        return true;
    }

    private boolean setQuantity(ShoppingItem item, String quantityText, String unit) {
        try {
            item.quantity = PantryRules.parseQuantity(quantityText);
        } catch (NumberFormatException e) {
            message.setValue(R.string.error_quantity);
            return false;
        }
        item.unit = item.quantity == null ? null : unit;
        return true;
    }

    public void removeItem(ShoppingList list, ShoppingItem item) {
        list.items.remove(item);
        update(list);
    }

    public void setBought(ShoppingList list, ShoppingItem item, boolean bought) {
        item.bought = bought;
        update(list);
    }

    public void markAll(ShoppingList list) {
        for (ShoppingItem item : list.items) item.bought = true;
        update(list);
    }

    public void archive(ShoppingList list) {
        list.archived = true;
        list.archivedAt = new Date();
        repository.save(userId, list, callback(v -> { }));
        message.setValue(R.string.list_archived);
    }

    public void reactivate(ShoppingList list) {
        ShoppingRules.reactivate(list, new Date());
        update(list);
    }

    public void delete(ShoppingList list) {
        repository.delete(userId, list, callback(v -> { }));
    }

    private void update(ShoppingList list) {
        if (ShoppingRules.shouldArchive(list)) archive(list);
        else repository.save(userId, list, callback(v -> { }));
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
                Log.e("Shopping", "Operation failed", e);
                message.setValue(R.string.error_generic);
            }
        };
    }

    @Override
    protected void onCleared() {
        if (registration != null) registration.remove();
    }
}
