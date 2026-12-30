package rs.ftn.recipeapp.ui.pantry;

import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.Observer;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.journeyapps.barcodescanner.ScanContract;
import com.journeyapps.barcodescanner.ScanOptions;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import rs.ftn.recipeapp.R;
import rs.ftn.recipeapp.data.local.PantryItem;
import rs.ftn.recipeapp.data.model.Ingredient;
import rs.ftn.recipeapp.domain.PantryRules;
import rs.ftn.recipeapp.domain.SessionManager;

public class PantryFragment extends Fragment implements PantryAdapter.Listener {
    private PantryViewModel viewModel;
    private final ActivityResultLauncher<ScanOptions> scanner = registerForActivityResult(
            new ScanContract(), result -> {
                if (result.getContents() == null) enterBarcode();
                else viewModel.lookup(result.getContents());
            });
    private final ActivityResultLauncher<String> cameraPermission = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted) {
                    openScanner();
                } else {
                    Toast.makeText(requireContext(), R.string.camera_denied,
                            Toast.LENGTH_LONG).show();
                    enterBarcode();
                }
            });

    public PantryFragment() {
        super(R.layout.fragment_pantry);
    }

    @Override
    public void onViewCreated(@NonNull View view, Bundle state) {
        TextView empty = view.findViewById(R.id.empty);
        View add = view.findViewById(R.id.add);
        View scan = view.findViewById(R.id.scan);
        String userId = SessionManager.getUserId(requireContext());
        if (userId == null) {
            empty.setText(R.string.login_required);
            empty.setVisibility(View.VISIBLE);
            add.setVisibility(View.GONE);
            scan.setVisibility(View.GONE);
            return;
        }
        PantryAdapter adapter = new PantryAdapter(this);
        RecyclerView list = view.findViewById(R.id.list);
        list.setLayoutManager(new LinearLayoutManager(requireContext()));
        list.setAdapter(adapter);
        add.setOnClickListener(v -> showForm(null));
        scan.setOnClickListener(v -> startScan());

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
        viewModel.getScanned().observe(getViewLifecycleOwner(), product -> {
            if (product == null) return;
            viewModel.scanShown();
            new ProductDialog(requireContext(), viewModel).showNew(product);
        });
        viewModel.getExisting().observe(getViewLifecycleOwner(), item -> {
            if (item == null) return;
            viewModel.scanShown();
            new ProductDialog(requireContext(), viewModel).showExisting(item);
        });
    }

    private void startScan() {
        if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.CAMERA)
                == PackageManager.PERMISSION_GRANTED) {
            openScanner();
        } else {
            cameraPermission.launch(Manifest.permission.CAMERA);
        }
    }

    private void openScanner() {
        scanner.launch(new ScanOptions()
                .setDesiredBarcodeFormats(ScanOptions.PRODUCT_CODE_TYPES)
                .setPrompt(getString(R.string.scan_prompt))
                .setBeepEnabled(false)
                .setOrientationLocked(false));
    }

    /** Rucni unos kada nema dozvole ili bar-kod nije procitan. */
    private void enterBarcode() {
        EditText input = new EditText(requireContext());
        input.setHint(R.string.barcode_hint);
        input.setInputType(InputType.TYPE_CLASS_NUMBER);
        FrameLayout box = new FrameLayout(requireContext());
        int padding = (int) (24 * getResources().getDisplayMetrics().density);
        box.setPadding(padding, 0, padding, 0);
        box.addView(input);

        AlertDialog dialog = new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.barcode_title)
                .setView(box)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.search, null)
                .show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            if (viewModel.lookup(input.getText().toString())) dialog.dismiss();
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
        ExpiryField expiry = new ExpiryField(form, item == null ? null : item.expiryDate);

        List<String> units = new ArrayList<>(Arrays.asList(PantryRules.UNITS));
        if (item != null && item.unit != null && !units.contains(item.unit)) units.add(item.unit);
        unit.setAdapter(new ArrayAdapter<>(requireContext(),
                android.R.layout.simple_spinner_dropdown_item, units));

        if (item != null) {
            ingredient.setText(item.name);
            brand.setText(item.brand);
            if (item.quantity != null) quantity.setText(PantryRules.formatQuantity(item.quantity));
            if (item.unit != null) unit.setSelection(units.indexOf(item.unit));
        }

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
                    expiry.getDate())) {
                dialog.dismiss();
            }
        });
    }
}
