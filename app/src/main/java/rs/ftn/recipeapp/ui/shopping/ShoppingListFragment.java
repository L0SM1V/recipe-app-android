package rs.ftn.recipeapp.ui.shopping;

import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.Observer;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import rs.ftn.recipeapp.R;
import rs.ftn.recipeapp.data.model.Ingredient;
import rs.ftn.recipeapp.data.model.ShoppingItem;
import rs.ftn.recipeapp.data.model.ShoppingList;
import rs.ftn.recipeapp.domain.IngredientNames;
import rs.ftn.recipeapp.domain.PantryRules;
import rs.ftn.recipeapp.domain.SessionManager;
import rs.ftn.recipeapp.domain.ShoppingRules;

public class ShoppingListFragment extends Fragment implements ShoppingItemAdapter.Listener {
    private static final String ARG_ID = "id";

    private ShoppingViewModel viewModel;
    private ShoppingItemAdapter adapter;
    private ShoppingList current;

    public ShoppingListFragment() {
        super(R.layout.fragment_shopping_list);
    }

    public static ShoppingListFragment newInstance(String id) {
        ShoppingListFragment fragment = new ShoppingListFragment();
        Bundle args = new Bundle();
        args.putString(ARG_ID, id);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onViewCreated(@NonNull View view, Bundle state) {
        String userId = SessionManager.getUserId(requireContext());
        View content = view.findViewById(R.id.content);
        content.setVisibility(View.GONE);
        if (userId == null) return;

        adapter = new ShoppingItemAdapter(this);
        RecyclerView list = view.findViewById(R.id.list);
        list.setLayoutManager(new LinearLayoutManager(requireContext()));
        list.setAdapter(adapter);

        viewModel = new ViewModelProvider(this).get(ShoppingViewModel.class);
        viewModel.start(userId);
        viewModel.loadIngredients();
        viewModel.getLists().observe(getViewLifecycleOwner(), lists -> {
            if (lists == null) return;
            for (ShoppingList item : lists) {
                if (!item.id.equals(requireArguments().getString(ARG_ID))) continue;
                current = item;
                content.setVisibility(View.VISIBLE);
                showList(view);
            }
        });
        viewModel.getMessage().observe(getViewLifecycleOwner(), message -> {
            if (message == null) return;
            Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show();
            viewModel.messageShown();
        });

        view.findViewById(R.id.add).setOnClickListener(v -> showItemForm(null));
        view.findViewById(R.id.edit_list).setOnClickListener(v -> ShoppingListDialog.show(
                requireContext(), viewModel, current, R.string.edit));
        view.findViewById(R.id.mark_all).setOnClickListener(v -> viewModel.markAll(current));
        view.findViewById(R.id.archive).setOnClickListener(v -> viewModel.archive(current));
        view.findViewById(R.id.reactivate).setOnClickListener(v -> viewModel.reactivate(current));
        view.findViewById(R.id.copy).setOnClickListener(v -> copyList());
        view.findViewById(R.id.delete_list).setOnClickListener(v -> confirmDelete());
    }

    private void showList(View view) {
        TextView title = view.findViewById(R.id.title);
        title.setText(current.name);
        TextView info = view.findViewById(R.id.info);
        info.setText(ShoppingListsAdapter.describe(requireContext(), current));
        view.findViewById(R.id.empty).setVisibility(
                current.items.isEmpty() ? View.VISIBLE : View.GONE);
        adapter.setList(current);

        int active = current.archived ? View.GONE : View.VISIBLE;
        view.findViewById(R.id.add).setVisibility(active);
        view.findViewById(R.id.edit_list).setVisibility(active);
        view.findViewById(R.id.mark_all).setVisibility(active);
        view.findViewById(R.id.archive).setVisibility(active);
        int archived = current.archived ? View.VISIBLE : View.GONE;
        view.findViewById(R.id.reactivate).setVisibility(archived);
        view.findViewById(R.id.copy).setVisibility(archived);
    }

    private void copyList() {
        ShoppingList copy = new ShoppingList();
        copy.name = current.name;
        copy.permanent = current.permanent;
        copy.items = ShoppingRules.copyItems(current);
        ShoppingListDialog.show(requireContext(), viewModel, copy, R.string.new_list);
    }

    private void confirmDelete() {
        new MaterialAlertDialogBuilder(requireContext())
                .setMessage(getString(R.string.delete_confirm, current.name))
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.delete, (d, w) -> {
                    viewModel.delete(current);
                    getParentFragmentManager().popBackStack();
                })
                .show();
    }

    @Override
    public void onBought(ShoppingItem item, boolean bought) {
        viewModel.setBought(current, item, bought);
    }

    @Override
    public void onEdit(ShoppingItem item) {
        showItemForm(item);
    }

    @Override
    public void onDelete(ShoppingItem item) {
        viewModel.removeItem(current, item);
    }

    private void showItemForm(@Nullable ShoppingItem item) {
        View form = getLayoutInflater().inflate(R.layout.dialog_shopping_item, null);
        AutoCompleteTextView ingredient = form.findViewById(R.id.ingredient);
        EditText quantity = form.findViewById(R.id.quantity);
        Spinner unit = form.findViewById(R.id.unit);

        List<String> units = new ArrayList<>(Arrays.asList(PantryRules.UNITS));
        if (item != null && item.unit != null && !units.contains(item.unit)) units.add(item.unit);
        unit.setAdapter(new ArrayAdapter<>(requireContext(),
                android.R.layout.simple_spinner_dropdown_item, units));
        if (item != null) {
            ingredient.setVisibility(View.GONE);
            if (item.quantity != null) quantity.setText(PantryRules.formatQuantity(item.quantity));
            if (item.unit != null) unit.setSelection(units.indexOf(item.unit));
        }

        ingredient.setOnItemClickListener((parent, v, position, id) -> {
            Ingredient selected = IngredientNames.find(viewModel.getIngredients().getValue(),
                    String.valueOf(parent.getItemAtPosition(position)));
            if (selected != null && units.contains(selected.unit)) {
                unit.setSelection(units.indexOf(selected.unit));
            }
        });
        Observer<List<Ingredient>> loaded = ingredients -> ingredient.setAdapter(
                new ArrayAdapter<>(requireContext(), android.R.layout.simple_dropdown_item_1line,
                        IngredientNames.labels(ingredients)));
        viewModel.getIngredients().observe(getViewLifecycleOwner(), loaded);

        AlertDialog dialog = new MaterialAlertDialogBuilder(requireContext())
                .setTitle(item == null ? getString(R.string.add) : item.name)
                .setView(form)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.save, null)
                .setOnDismissListener(d -> viewModel.getIngredients().removeObserver(loaded))
                .show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String quantityText = quantity.getText().toString();
            String unitText = String.valueOf(unit.getSelectedItem());
            boolean saved = item == null
                    ? viewModel.addItem(current, ingredient.getText().toString(), quantityText, unitText)
                    : viewModel.editItem(current, item, quantityText, unitText);
            if (saved) dialog.dismiss();
        });
    }
}
