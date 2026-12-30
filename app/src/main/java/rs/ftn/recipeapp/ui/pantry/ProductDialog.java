package rs.ftn.recipeapp.ui.pantry;

import android.content.Context;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import rs.ftn.recipeapp.R;
import rs.ftn.recipeapp.data.local.PantryItem;
import rs.ftn.recipeapp.data.model.Ingredient;
import rs.ftn.recipeapp.data.model.Product;
import rs.ftn.recipeapp.data.model.ReferenceItem;
import rs.ftn.recipeapp.domain.PantryRules;

/** Forma poslije skeniranja: novi proizvod ili povecanje kolicine postojeceg. */
final class ProductDialog {
    private final Context context;
    private final PantryViewModel viewModel;
    private final View form;
    private final EditText packageQuantity;
    private final EditText pieces;
    private final Spinner unit;

    ProductDialog(Context context, PantryViewModel viewModel) {
        this.context = context;
        this.viewModel = viewModel;
        form = LayoutInflater.from(context).inflate(R.layout.dialog_product, null);
        packageQuantity = form.findViewById(R.id.package_quantity);
        pieces = form.findViewById(R.id.pieces);
        unit = form.findViewById(R.id.unit);
    }

    void showNew(Product product) {
        AutoCompleteTextView name = form.findViewById(R.id.name);
        Spinner category = form.findViewById(R.id.category);
        EditText brand = form.findViewById(R.id.brand);
        form.findViewById(R.id.existing).setVisibility(View.GONE);

        List<String> labels = new ArrayList<>();
        for (Ingredient i : viewModel.getIngredients().getValue()) {
            labels.add(PantryViewModel.label(i));
        }
        name.setAdapter(new ArrayAdapter<>(context,
                android.R.layout.simple_dropdown_item_1line, labels));
        List<ReferenceItem> categories = viewModel.getCategories();
        List<String> categoryNames = new ArrayList<>();
        int other = 0;
        for (ReferenceItem item : categories) {
            if ("other".equals(item.id)) other = categoryNames.size();
            categoryNames.add(item.name);
        }
        category.setAdapter(new ArrayAdapter<>(context,
                android.R.layout.simple_spinner_dropdown_item, categoryNames));
        category.setSelection(other);

        // kategorija se bira samo za namirnicu koje jos nema u bazi
        View categoryBox = form.findViewById(R.id.category_box);
        name.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) { }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) { }

            @Override
            public void afterTextChanged(Editable s) {
                categoryBox.setVisibility(viewModel.find(s.toString()) == null
                        ? View.VISIBLE : View.GONE);
            }
        });
        name.setText(product.name, false);
        brand.setText(product.brand);
        if (product.quantity == null) {
            fillPackage(1.0, "kom");
        } else {
            fillPackage(product.quantity, product.unit);
        }
        ExpiryField expiry = new ExpiryField(form, null);

        show(R.string.new_product, () -> {
            int position = category.getSelectedItemPosition();
            String categoryId = position < 0 ? null : categories.get(position).id;
            return viewModel.saveProduct(product, name.getText().toString(), categoryId,
                    brand.getText().toString(), packageQuantity.getText().toString(),
                    String.valueOf(unit.getSelectedItem()), pieces.getText().toString(),
                    expiry.getDate());
        });
    }

    void showExisting(PantryItem item) {
        form.findViewById(R.id.product_box).setVisibility(View.GONE);
        form.findViewById(R.id.expiry).setVisibility(View.GONE);
        form.findViewById(R.id.clear_expiry).setVisibility(View.GONE);
        TextView existing = form.findViewById(R.id.existing);
        String amount = item.quantity == null ? "–"
                : PantryRules.formatQuantity(item.quantity) + " " + item.unit;
        existing.setText(context.getString(R.string.product_exists, item.name, amount));
        fillPackage(item.packageQuantity, item.unit);
        unit.setEnabled(item.unit == null);

        show(R.string.increase_quantity, () -> viewModel.increase(item,
                packageQuantity.getText().toString(), String.valueOf(unit.getSelectedItem()),
                pieces.getText().toString()));
    }

    private void fillPackage(Double quantity, String selectedUnit) {
        List<String> units = new ArrayList<>(Arrays.asList(PantryRules.UNITS));
        if (selectedUnit != null && !units.contains(selectedUnit)) units.add(selectedUnit);
        unit.setAdapter(new ArrayAdapter<>(context,
                android.R.layout.simple_spinner_dropdown_item, units));
        if (selectedUnit != null) unit.setSelection(units.indexOf(selectedUnit));
        if (quantity != null) packageQuantity.setText(PantryRules.formatQuantity(quantity));
        pieces.setText("1");
    }

    private interface SaveAction {
        boolean save();
    }

    private void show(int title, SaveAction action) {
        AlertDialog dialog = new MaterialAlertDialogBuilder(context)
                .setTitle(title)
                .setView(form)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.save, null)
                .show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            if (action.save()) dialog.dismiss();
        });
    }
}
