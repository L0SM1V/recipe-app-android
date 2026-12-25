package rs.ftn.recipeapp.ui.map;

import android.app.Application;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.google.firebase.firestore.ListenerRegistration;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import rs.ftn.recipeapp.data.model.GeoPlace;
import rs.ftn.recipeapp.data.model.Recipe;
import rs.ftn.recipeapp.data.model.ReferenceItem;
import rs.ftn.recipeapp.data.repository.Collections;
import rs.ftn.recipeapp.data.repository.DataCallback;
import rs.ftn.recipeapp.data.repository.MapRepository;
import rs.ftn.recipeapp.data.repository.PlaceGeocoder;
import rs.ftn.recipeapp.data.repository.ReferenceRepository;
import rs.ftn.recipeapp.domain.MapFilter;

public class MapViewModel extends AndroidViewModel {
    private final MutableLiveData<List<Recipe>> recipes = new MutableLiveData<>(new ArrayList<>());
    private final PlaceGeocoder geocoder;
    private final ListenerRegistration registration;
    public final Map<String, String> dishTypes = new HashMap<>();
    public List<ReferenceItem> dishItems = new ArrayList<>();
    public List<ReferenceItem> mealItems = new ArrayList<>();
    public MapFilter filter = new MapFilter();

    public MapViewModel(@NonNull Application application) {
        super(application);
        geocoder = new PlaceGeocoder(application);
        ReferenceRepository reference = new ReferenceRepository();
        reference.getAll(Collections.DISH_TYPES, callback(items -> {
            dishItems = items;
            for (ReferenceItem item : items) dishTypes.put(item.id, item.name);
            recipes.setValue(recipes.getValue());
        }));
        reference.getAll(Collections.MEAL_TYPES, callback(items -> mealItems = items));
        registration = new MapRepository().listenRecipes(callback(data -> {
            recipes.setValue(data);
            for (Recipe r : data) {
                locate(r.origin);
                locate(r.authorRegion);
            }
        }));
    }

    public LiveData<List<Recipe>> getRecipes() { return recipes; }

    public PlaceGeocoder getGeocoder() { return geocoder; }

    // koordinate se cuvaju samo u memoriji
    private void locate(GeoPlace place) {
        if (place == null || place.country == null || place.latitude != null) return;
        StringBuilder name = new StringBuilder();
        if (place.city != null) name.append(place.city).append(", ");
        if (place.region != null) name.append(place.region).append(", ");
        name.append(place.country);
        geocoder.find(name.toString(), point -> {
            if (point == null) return;
            place.latitude = point[0];
            place.longitude = point[1];
            recipes.setValue(recipes.getValue());
        });
    }

    private interface Success<T> {
        void accept(T data);
    }

    private <T> DataCallback<T> callback(Success<T> success) {
        return new DataCallback<T>() {
            @Override
            public void onSuccess(T data) { success.accept(data); }

            @Override
            public void onError(Exception e) { Log.e("Map", "Load failed", e); }
        };
    }

    @Override
    protected void onCleared() {
        registration.remove();
        geocoder.close();
    }
}