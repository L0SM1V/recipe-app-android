package rs.ftn.recipeapp.ui.suggestion;

import android.util.Log;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.google.firebase.firestore.ListenerRegistration;

import java.util.ArrayList;
import java.util.List;

import rs.ftn.recipeapp.R;
import rs.ftn.recipeapp.data.model.CategorySuggestion;
import rs.ftn.recipeapp.data.model.Ingredient;
import rs.ftn.recipeapp.data.model.ReferenceItem;
import rs.ftn.recipeapp.data.repository.Collections;
import rs.ftn.recipeapp.data.repository.DataCallback;
import rs.ftn.recipeapp.data.repository.ReferenceRepository;
import rs.ftn.recipeapp.data.repository.SuggestionRepository;

public class SuggestionViewModel extends ViewModel {
    private final SuggestionRepository repository = new SuggestionRepository();
    private final MutableLiveData<List<Ingredient>> ingredients = new MutableLiveData<>(new ArrayList<>());
    private final MutableLiveData<List<CategorySuggestion>> pending = new MutableLiveData<>(new ArrayList<>());
    private final MutableLiveData<Integer> message = new MutableLiveData<>();
    private List<ReferenceItem> categories = new ArrayList<>();
    private ListenerRegistration pendingRegistration;
    private ListenerRegistration categoryRegistration;

    public LiveData<List<Ingredient>> getIngredients() { return ingredients; }

    public LiveData<List<CategorySuggestion>> getPending() { return pending; }

    public LiveData<Integer> getMessage() { return message; }

    public void messageShown() { message.setValue(null); }

    public List<ReferenceItem> getCategories() { return categories; }

    public void loadIngredients() {
        repository.getIngredients(callback(ingredients::setValue));
    }

    public void listenPending() {
        if (pendingRegistration != null) return;
        pendingRegistration = repository.listenPending(callback(pending::setValue));
        categoryRegistration = new ReferenceRepository()
                .listen(Collections.CATEGORIES, callback(data -> categories = data));
    }

    /** Vraca true ako je forma ispravna i predlog poslat. */
    public boolean submit(String userId, String ingredientName, String name, String explanation) {
        Ingredient selected = null;
        for (Ingredient i : ingredients.getValue()) {
            if (i.name.equalsIgnoreCase(ingredientName.trim())) selected = i;
        }
        if (selected == null) {
            message.setValue(R.string.error_ingredient);
            return false;
        }
        if (name.trim().isEmpty()) {
            message.setValue(R.string.error_name_empty);
            return false;
        }
        CategorySuggestion s = new CategorySuggestion();
        s.userId = userId;
        s.ingredientId = selected.id;
        s.ingredientName = selected.name;
        s.proposedName = name.trim();
        s.explanation = explanation.trim();
        repository.submit(s, callback(v -> { }));
        message.setValue(R.string.sent);
        return true;
    }

    public void resolve(CategorySuggestion s, String status, String categoryName, String comment) {
        if (!CategorySuggestion.REJECTED.equals(status) && categoryName.trim().isEmpty()) {
            message.setValue(R.string.error_name_empty);
            return;
        }
        repository.resolve(s, status, categoryName.trim(), comment.trim(), categories,
                callback(v -> { }));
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
                Log.e("Suggestions", "Operation failed", e);
                message.setValue(R.string.error_generic);
            }
        };
    }

    @Override
    protected void onCleared() {
        if (pendingRegistration != null) pendingRegistration.remove();
        if (categoryRegistration != null) categoryRegistration.remove();
    }
}