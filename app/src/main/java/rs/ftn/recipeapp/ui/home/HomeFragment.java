package rs.ftn.recipeapp.ui.home;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.chip.ChipGroup;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import rs.ftn.recipeapp.R;
import rs.ftn.recipeapp.data.model.Recipe;
import rs.ftn.recipeapp.data.repository.Collections;
import rs.ftn.recipeapp.data.seed.HomeSeeder;
import rs.ftn.recipeapp.domain.SessionManager;
import rs.ftn.recipeapp.ui.common.RecipeNavigator;
import rs.ftn.recipeapp.ui.map.MapRecipeAdapter;

public class HomeFragment extends Fragment {
    private HomeViewModel viewModel;

    public HomeFragment() {
        super(R.layout.fragment_home);
    }

    @Override
    public void onViewCreated(@NonNull View view, Bundle state) {
        String userId = SessionManager.getUserId(requireContext());
        if ("dev-user".equals(userId)) HomeSeeder.seedIfNeeded();

        viewModel = new ViewModelProvider(this).get(HomeViewModel.class);
        MapRecipeAdapter adapter = new MapRecipeAdapter(this::describe,
                recipe -> RecipeNavigator.open(requireContext(), recipe, describe(recipe)));
        RecyclerView list = view.findViewById(R.id.list);
        list.setLayoutManager(new LinearLayoutManager(requireContext()));
        list.setAdapter(adapter);
        TextView empty = view.findViewById(R.id.empty);

        ChipGroup tabs = view.findViewById(R.id.tabs);
        tabs.check(viewModel.getTab());
        tabs.setOnCheckedStateChangeListener((group, ids) -> {
            if (ids.isEmpty()) return;
            int id = ids.get(0);
            boolean isPublic = id == R.id.chip_popular || id == R.id.chip_latest;
            if (!isPublic && userId == null) {
                openLogin();
                group.check(viewModel.getTab());
                return;
            }
            viewModel.setTab(id);
        });

        viewModel.getItems().observe(getViewLifecycleOwner(), items -> {
            adapter.setItems(items);
            empty.setText(R.string.home_empty);
            empty.setVisibility(items.isEmpty() ? View.VISIBLE : View.GONE);
        });
    }

    // PRIVREMENO: student 1 ovdje otvara ekran za prijavu.
    private void openLogin() {
        getParentFragmentManager().beginTransaction()
                .replace(R.id.fragment_container, rs.ftn.recipeapp.ui.common.PlaceholderFragment
                        .newInstance(getString(R.string.login_required)))
                .addToBackStack(null)
                .commit();
    }

    /** Osnovne informacije o receptu. */
    private String describe(Recipe r) {
        List<String> diets = new ArrayList<>();
        for (String id : r.dietTypeIds) diets.add(name(Collections.DIET_TYPES, id));
        List<String> allergens = new ArrayList<>();
        for (String id : r.allergenIds) allergens.add(name(Collections.ALLERGENS, id));
        String rating = r.ratingCount > 0
                ? String.format(Locale.getDefault(), "%.1f", r.ratingAverage) : "–";
        return r.authorName
                + "\n" + name(Collections.MEAL_TYPES, r.mealTypeId)
                + " · " + name(Collections.DISH_TYPES, r.dishTypeId)
                + (diets.isEmpty() ? "" : " · " + android.text.TextUtils.join(", ", diets))
                + "\nAlergeni: " + (allergens.isEmpty() ? "–" : android.text.TextUtils.join(", ", allergens))
                + "\nPorcije: " + r.servings + " · " + r.totalTimeMinutes + " min · ★ " + rating;
    }

    private String name(String collection, String id) {
        String name = viewModel.names.get(collection + "/" + id);
        return name == null ? "–" : name;
    }
}