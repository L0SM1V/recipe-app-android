package rs.ftn.recipeapp.ui.admin;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.ListView;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;

import rs.ftn.recipeapp.R;
import rs.ftn.recipeapp.data.repository.Collections;
import rs.ftn.recipeapp.ui.suggestion.SuggestionReviewFragment;

public class AdminFragment extends Fragment {
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle state) {
        String[] collections = {Collections.MEAL_TYPES, Collections.DISH_TYPES,
                Collections.DIET_TYPES, Collections.CATEGORIES, Collections.ALLERGENS};
        String[] titles = {getString(R.string.meal_types), getString(R.string.dish_types),
                getString(R.string.diet_types), getString(R.string.ingredient_categories),
                getString(R.string.allergens), getString(R.string.suggestions)};

        ListView list = new ListView(requireContext());
        list.setAdapter(new ArrayAdapter<>(requireContext(),
                android.R.layout.simple_list_item_1, titles));
        list.setOnItemClickListener((parent, view, position, id) -> {
            Fragment next = position < collections.length
                    ? ReferenceListFragment.newInstance(collections[position], titles[position])
                    : new SuggestionReviewFragment();
            getParentFragmentManager().beginTransaction()
                    .replace(R.id.fragment_container, next)
                    .addToBackStack(null)
                    .commit();
        });
        return list;
    }
}