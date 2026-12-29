package rs.ftn.recipeapp.ui.pantry;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.Button;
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
import java.util.Calendar;
import java.util.List;

import rs.ftn.recipeapp.R;
import rs.ftn.recipeapp.data.local.PantryItem;
import rs.ftn.recipeapp.data.model.Ingredient;
import rs.ftn.recipeapp.domain.PantryRules;
import rs.ftn.recipeapp.domain.SessionManager;

public class PantryFragment extends Fragment implements PantryAdapter.Listener {
    private PantryViewModel viewModel;

    public PantryFragment() {
        super(R.layout.fragment_pantry);
    }

    @Override
    public void onViewCreated(@NonNull View view, Bundle state) {
        TextView empty = view.findViewById(R.id.empty);
        View add = view.findViewById(R.id.add);
        String userId = SessionManager.getUserId(requireContext());
        if (userId == null) {
            empty.setText(R.string.login_required);
            empty.setVisibility(View.VISIBLE);
            add.setVisibility(View.GONE);
            return;
        }
        PantryAdapter adapter = new PantryAdapter(this);
        RecyclerView list = view.findViewById(R.id.list);
        list.setLayoutManager(new LinearLayoutManager(requireContext()));
        list.setAdapter(adapter);
        add.setOnClickListener(v -> showForm(null));

        viewModel = new ViewModelProvider(this).get(PantryViewModel.class);
        viewModel.start(userId);
        viewModel.getItems().observe(getViewLifecycleOwner(), items -> {
            adapter.setItems(items);
            empty.setVisibility(items.isEmpty() ? View.VISIBLE : View.GONE);
        });
        viewModel.getMessage().observe(getViewLifecycleOwner(), message -> {
            if (message == null) return;
            Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show();
            viewModel.messageShown();
        });
    }

    @Override
    public void onEdit(PantryItem item) {
        showForm(item);
    }

    @Override
    public void onDelete(PantryItem item) {
        new MaterialAlertDialogBuilder(requireContext())
                .setMessage(getString(R.string.delete_confirm, item.name))
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.delete, (d, w) -> viewModel.delete(item))
                .show();
    }

    private void showForm(@Nullable PantryItem item) {
        View form = getLayoutInflater().inflate(R.layout.dialog_pantry_item, null);
        AutoCompleteTextView ingredient = form.findViewById(R.id.ingredient);
        EditText brand = form.findViewById(R.id.brand);
        EditText quantity = form.findViewById(R.id.quantity);
        Spinner unit = form.findViewById(R.id.unit);
        Button expiry = form.findViewById(R.id.expiry);
        View clearExpiry = form.findViewById(R.id.clear_expiry);

        List<String> units = new ArrayList<>(Arrays.asList(PantryRules.UNITS));
        if (item != null && item.unit != null && !units.contains(item.unit)) units.add(item.unit);
        unit.setAdapter(new ArrayAdapter<>(requireContext(),
                android.R.layout.simple_spinner_dropdown_item, units));

        Long[] expiryDate = {item == null ? null : item.expiryDate};
        if (item != null) {
            ingredient.setText(item.name);
            brand.setText(item.brand);
            if (item.quantity != null) quantity.setText(PantryRules.formatQuantity(item.quantity));
            if (item.unit != null) unit.setSelection(units.indexOf(item.unit));
        }
        showExpiry(expiry, clearExpiry, expiryDate[0]);
        expiry.setOnClickListener(v -> pickDate(expiryDate[0], date -> {
            expiryDate[0] = date;
            showExpiry(expiry, clearExpiry, date);
        }));
        clearExpiry.setOnClickListener(v -> {
            expiryDate[0] = null;
            showExpiry(expiry, clearExpiry, null);
        });

        ingredient.setOnItemClickListener((parent, v, position, id) -> {
            Ingredient selected = viewModel.find(String.valueOf(parent.getItemAtPosition(position)));
            if (selected == null) return;
            if (units.contains(selected.unit)) unit.setSelection(units.indexOf(selected.unit));
            if (selected.branded) brand.setText(selected.brand);
        });
        Observer<List<Ingredient>> loaded = ingredients -> {
            List<String> labels = new ArrayList<>();
            for (Ingredient i : ingredients) labels.add(PantryViewModel.label(i));
            ingredient.setAdapter(new ArrayAdapter<>(requireContext(),
                    android.R.layout.simple_dropdown_item_1line, labels));
        };
        viewModel.getIngredients().observe(getViewLifecycleOwner(), loaded);

        AlertDialog dialog = new MaterialAlertDialogBuilder(requireContext())
                .setTitle(item == null ? R.string.add : R.string.edit)
                .setView(form)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.save, null)
                .setOnDismissListener(d -> viewModel.getIngredients().removeObserver(loaded))
                .show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            if (viewModel.save(item, ingredient.getText().toString(), brand.getText().toString(),
                    quantity.getText().toString(), String.valueOf(unit.getSelectedItem()),
                    expiryDate[0])) {
                dialog.dismiss();
            }
        });
    }

    private void showExpiry(Button expiry, View clear, @Nullable Long date) {
        expiry.setText(date == null ? getString(R.string.pick_expiry)
                : getString(R.string.expires_on, PantryRules.formatDate(date)));
        clear.setVisibility(date == null ? View.GONE : View.VISIBLE);
    }

    private interface DateListener {
        void onDate(long date);
    }

    private void pickDate(@Nullable Long current, DateListener listener) {
        Calendar start = Calendar.getInstance();
        if (current != null) start.setTimeInMillis(current);
        new DatePickerDialog(requireContext(), (picker, year, month, day) -> {
            Calendar picked = Calendar.getInstance();
            picked.set(year, month, day);
            listener.onDate(PantryRules.startOfDay(picked.getTimeInMillis()));
        }, start.get(Calendar.YEAR), start.get(Calendar.MONTH),
                start.get(Calendar.DAY_OF_MONTH)).show();
    }
}
