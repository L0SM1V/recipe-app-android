package rs.ftn.recipeapp.ui.home;

import android.app.Application;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.google.firebase.firestore.ListenerRegistration;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;

import rs.ftn.recipeapp.R;
import rs.ftn.recipeapp.data.model.Recipe;
import rs.ftn.recipeapp.data.model.ReferenceItem;
import rs.ftn.recipeapp.data.repository.Collections;
import rs.ftn.recipeapp.data.repository.DataCallback;
import rs.ftn.recipeapp.data.repository.HistoryRepository;
import rs.ftn.recipeapp.data.repository.HomeRepository;
import rs.ftn.recipeapp.data.repository.MapRepository;
import rs.ftn.recipeapp.data.repository.ReferenceRepository;
import rs.ftn.recipeapp.domain.HomeSelector;
import rs.ftn.recipeapp.domain.SessionManager;

public class HomeViewModel extends AndroidViewModel {
    private final MutableLiveData<List<Recipe>> items = new MutableLiveData<>(new ArrayList<>());
    private final List<ListenerRegistration> registrations = new ArrayList<>();
    public final Map<String, String> names = new HashMap<>();
    private List<Recipe> recipes = new ArrayList<>();
    private Map<String, List<Integer>> ratings = new HashMap<>();
    private List<String> viewed = new ArrayList<>();
    private List<String> cooked = new ArrayList<>();
    private Set<String> pantry = new HashSet<>();
    private int tab = R.id.chip_popular;

    public HomeViewModel(@NonNull Application application) {
        super(application);
        ReferenceRepository reference = new ReferenceRepository();
        String[] collections = {Collections.MEAL_TYPES, Collections.DISH_TYPES,
                Collections.DIET_TYPES, Collections.ALLERGENS};
        for (String collection : collections) {
            reference.getAll(collection, callback(data -> {
                // isti ID moze postojati u vise sifarnika
                for (ReferenceItem item : data) names.put(collection + "/" + item.id, item.name);
                publish();
            }));
        }
        registrations.add(new MapRepository().listenRecipes(callback(data -> {
            recipes = data;
            publish();
        })));
        HomeRepository repository = new HomeRepository();
        registrations.add(repository.listenRatings(daysAgo(30), callback(data -> {
            ratings = data;
            publish();
        })));
        String userId = SessionManager.getUserId(application);
        if (userId == null) return;
        registrations.add(repository.listenHistory(userId, HistoryRepository.VIEWED, daysAgo(7),
                callback(data -> {
                    viewed = data;
                    publish();
                })));
        registrations.add(repository.listenHistory(userId, HistoryRepository.COOKED, null,
                callback(data -> {
                    cooked = data;
                    publish();
                })));
        registrations.add(repository.listenPantry(userId, callback(data -> {
            pantry = data;
            publish();
        })));
    }

    public LiveData<List<Recipe>> getItems() { return items; }

    public int getTab() { return tab; }

    public void setTab(int chipId) {
        tab = chipId;
        publish();
    }

    private void publish() {
        if (tab == R.id.chip_latest) items.setValue(HomeSelector.latest(recipes));
        else if (tab == R.id.chip_viewed) items.setValue(HomeSelector.inOrder(recipes, viewed));
        else if (tab == R.id.chip_cooked) items.setValue(HomeSelector.inOrder(recipes, cooked));
        else if (tab == R.id.chip_cookable) items.setValue(HomeSelector.cookable(recipes, pantry));
        else items.setValue(HomeSelector.popular(recipes, ratings));
    }

    private static Date daysAgo(int days) {
        return new Date(System.currentTimeMillis() - TimeUnit.DAYS.toMillis(days));
    }

    private interface Success<T> {
        void accept(T data);
    }

    private <T> DataCallback<T> callback(Success<T> success) {
        return new DataCallback<T>() {
            @Override
            public void onSuccess(T data) { success.accept(data); }

            @Override
            public void onError(Exception e) { Log.e("Home", "Load failed", e); }
        };
    }

    @Override
    protected void onCleared() {
        for (ListenerRegistration registration : registrations) registration.remove();
    }
}