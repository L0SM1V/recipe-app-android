package rs.ftn.recipeapp.ui.suggestion;

import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import java.util.ArrayList;
import java.util.List;

import rs.ftn.recipeapp.R;
import rs.ftn.recipeapp.data.model.Ingredient;
import rs.ftn.recipeapp.domain.SessionManager;

public class SuggestCategoryFragment extends Fragment {
    public SuggestCategoryFragment() {
        super(R.layout.fragment_suggest_category);
    }

    @Override
    public void onViewCreated(@NonNull View view, Bundle state) {
        String userId = SessionManager.getUserId(requireContext());
        View send = view.findViewById(R.id.send);
        if (userId == null) {
            ((TextView) view.findViewById(R.id.title)).setText(R.string.login_required);
            send.setEnabled(false);
            return;
        }
        AutoCompleteTextView ingredient = view.findViewById(R.id.ingredient);
        EditText name = view.findViewById(R.id.name);
        EditText explanation = view.findViewById(R.id.explanation);

        SuggestionViewModel viewModel = new ViewModelProvider(this).get(SuggestionViewModel.class);
        viewModel.getIngredients().observe(getViewLifecycleOwner(), items -> {
            List<String> names = new ArrayList<>();
            for (Ingredient i : items) names.add(i.name);
            ingredient.setAdapter(new ArrayAdapter<>(requireContext(),
                    android.R.layout.simple_dropdown_item_1line, names));
        });
        viewModel.getMessage().observe(getViewLifecycleOwner(), message -> {
            if (message == null) return;
            Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show();
            viewModel.messageShown();
        });
        viewModel.loadIngredients();

        send.setOnClickListener(v -> {
            if (viewModel.submit(userId, ingredient.getText().toString(),
                    name.getText().toString(), explanation.getText().toString())) {
                ingredient.setText("");
                name.setText("");
                explanation.setText("");
            }
        });
    }
}