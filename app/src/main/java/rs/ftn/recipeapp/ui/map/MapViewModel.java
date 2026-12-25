package rs.ftn.recipeapp.ui.map;

import android.util.Log;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.google.firebase.firestore.ListenerRegistration;

import java.util.ArrayList;
import java.util.List;

import rs.ftn.recipeapp.data.model.Recipe;
import rs.ftn.recipeapp.data.repository.DataCallback;
import rs.ftn.recipeapp.data.repository.MapRepository;

public class MapViewModel extends ViewModel {
    private final MutableLiveData<List<Recipe>> recipes = new MutableLiveData<>(new ArrayList<>());
    private final ListenerRegistration registration;

    public MapViewModel() {
        registration = new MapRepository().listenRecipes(new DataCallback<List<Recipe>>() {
            @Override
            public void onSuccess(List<Recipe> data) { recipes.setValue(data); }

            @Override
            public void onError(Exception e) { Log.e("Map", "Load failed", e); }
        });
    }

    public LiveData<List<Recipe>> getRecipes() { return recipes; }

    @Override
    protected void onCleared() {
        registration.remove();
    }
}