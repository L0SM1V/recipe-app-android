package rs.ftn.recipeapp.ui.shopping;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.chip.ChipGroup;

import java.util.List;

import rs.ftn.recipeapp.R;
import rs.ftn.recipeapp.data.model.ShoppingList;
import rs.ftn.recipeapp.domain.SessionManager;
import rs.ftn.recipeapp.domain.ShoppingRules;

public class ShoppingFragment extends Fragment {
    public ShoppingFragment() {
        super(R.layout.fragment_shopping);
    }

    @Override
    public void onViewCreated(@NonNull View view, Bundle state) {
        TextView empty = view.findViewById(R.id.empty);
        ChipGroup tabs = view.findViewById(R.id.tabs);
        View add = view.findViewById(R.id.add);
        String userId = SessionManager.getUserId(requireContext());
        if (userId == null) {
            empty.setText(R.string.login_required);
            empty.setVisibility(View.VISIBLE);
            tabs.setVisibility(View.GONE);
            add.setVisibility(View.GONE);
            return;
        }
        ShoppingListsAdapter adapter = new ShoppingListsAdapter(this::open);
        RecyclerView list = view.findViewById(R.id.list);
        list.setLayoutManager(new LinearLayoutManager(requireContext()));
        list.setAdapter(adapter);

        ShoppingViewModel viewModel = new ViewModelProvider(this).get(ShoppingViewModel.class);
        viewModel.start(userId);
        tabs.check(viewModel.getTab());
        tabs.setOnCheckedStateChangeListener((group, ids) -> {
            if (!ids.isEmpty()) viewModel.setTab(ids.get(0));
        });
        add.setOnClickListener(v -> ShoppingListDialog.show(requireContext(), viewModel,
                new ShoppingList(), R.string.new_list));

        viewModel.getLists().observe(getViewLifecycleOwner(), lists -> {
            if (lists == null) return;
            boolean archived = viewModel.getTab() == R.id.chip_archive;
            List<ShoppingList> selected = ShoppingRules.select(lists, archived);
            adapter.setItems(selected);
            empty.setText(archived ? R.string.archive_empty : R.string.shopping_empty);
            empty.setVisibility(selected.isEmpty() ? View.VISIBLE : View.GONE);
        });
        viewModel.getMessage().observe(getViewLifecycleOwner(), message -> {
            if (message == null) return;
            Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show();
            viewModel.messageShown();
        });
    }

    private void open(ShoppingList list) {
        getParentFragmentManager().beginTransaction()
                .replace(R.id.fragment_container, ShoppingListFragment.newInstance(list.id))
                .addToBackStack(null)
                .commit();
    }
}
