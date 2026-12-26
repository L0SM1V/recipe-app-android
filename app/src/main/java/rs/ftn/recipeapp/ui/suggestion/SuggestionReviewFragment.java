package rs.ftn.recipeapp.ui.suggestion;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.ArrayList;
import java.util.List;

import rs.ftn.recipeapp.R;
import rs.ftn.recipeapp.data.model.CategorySuggestion;
import rs.ftn.recipeapp.data.model.ReferenceItem;

public class SuggestionReviewFragment extends Fragment {
    private SuggestionViewModel viewModel;
    private List<CategorySuggestion> items = new ArrayList<>();

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle state) {
        return new ListView(requireContext());
    }

    @Override
    public void onViewCreated(@NonNull View view, Bundle state) {
        ListView list = (ListView) view;
        viewModel = new ViewModelProvider(this).get(SuggestionViewModel.class);
        viewModel.getPending().observe(getViewLifecycleOwner(), data -> {
            items = data;
            List<String> rows = new ArrayList<>();
            for (CategorySuggestion s : data) rows.add(s.ingredientName + " → " + s.proposedName);
            if (data.isEmpty()) rows.add(getString(R.string.no_suggestions));
            list.setAdapter(new ArrayAdapter<>(requireContext(),
                    android.R.layout.simple_list_item_1, rows));
        });
        viewModel.getMessage().observe(getViewLifecycleOwner(), message -> {
            if (message == null) return;
            Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show();
            viewModel.messageShown();
        });
        list.setOnItemClickListener((parent, row, position, id) -> {
            if (position < items.size()) showDecision(items.get(position));
        });
        viewModel.listenPending();
    }

    private void showDecision(CategorySuggestion s) {
        LinearLayout box = new LinearLayout(requireContext());
        box.setOrientation(LinearLayout.VERTICAL);
        int padding = (int) (24 * getResources().getDisplayMetrics().density);
        box.setPadding(padding, 0, padding, 0);

        List<String> names = new ArrayList<>();
        for (ReferenceItem c : viewModel.getCategories()) names.add(c.name);
        AutoCompleteTextView other = new AutoCompleteTextView(requireContext());
        other.setHint(R.string.other_category);
        other.setThreshold(1);
        other.setAdapter(new ArrayAdapter<>(requireContext(),
                android.R.layout.simple_dropdown_item_1line, names));
        EditText comment = new EditText(requireContext());
        comment.setHint(R.string.comment_hint);
        box.addView(other);
        box.addView(comment);

        String details = s.ingredientName + " → " + s.proposedName;
        if (!s.explanation.isEmpty()) details += "\n" + s.explanation;

        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(details)
                .setView(box)
                .setPositiveButton(R.string.accept, (d, w) -> viewModel.resolve(s,
                        CategorySuggestion.ACCEPTED, s.proposedName, comment.getText().toString()))
                .setNegativeButton(R.string.reject, (d, w) -> viewModel.resolve(s,
                        CategorySuggestion.REJECTED, "", comment.getText().toString()))
                .setNeutralButton(R.string.other_category, (d, w) -> viewModel.resolve(s,
                        CategorySuggestion.CHANGED, other.getText().toString(),
                        comment.getText().toString()))
                .show();
    }
}