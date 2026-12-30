package rs.ftn.recipeapp.ui.shopping;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.EditText;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.Calendar;
import java.util.Date;

import rs.ftn.recipeapp.R;
import rs.ftn.recipeapp.data.model.ShoppingList;
import rs.ftn.recipeapp.domain.ShoppingRules;

/** Naziv, vrijeme kupovine i trajnost liste. */
final class ShoppingListDialog {
    private final Context context;
    private final Button pick;
    private final View clear;
    private Date date;

    private ShoppingListDialog(Context context, View form, @Nullable Date initial) {
        this.context = context;
        pick = form.findViewById(R.id.date);
        clear = form.findViewById(R.id.clear_date);
        pick.setOnClickListener(v -> openDatePicker());
        clear.setOnClickListener(v -> setDate(null));
        setDate(initial);
    }

    static void show(Context context, ShoppingViewModel viewModel, ShoppingList list, int title) {
        View form = LayoutInflater.from(context).inflate(R.layout.dialog_shopping_list, null);
        EditText name = form.findViewById(R.id.name);
        CompoundButton permanent = form.findViewById(R.id.permanent);
        name.setText(list.name);
        permanent.setChecked(list.permanent);
        ShoppingListDialog fields = new ShoppingListDialog(context, form, list.shoppingAt);

        AlertDialog dialog = new MaterialAlertDialogBuilder(context)
                .setTitle(title)
                .setView(form)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.save, null)
                .show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            if (viewModel.save(list, name.getText().toString(), fields.date,
                    permanent.isChecked())) {
                dialog.dismiss();
            }
        });
    }

    private void setDate(@Nullable Date value) {
        date = value;
        pick.setText(value == null ? context.getString(R.string.pick_shopping_date)
                : context.getString(R.string.planned_for, ShoppingRules.formatDateTime(value)));
        clear.setVisibility(value == null ? View.GONE : View.VISIBLE);
    }

    private void openDatePicker() {
        Calendar calendar = Calendar.getInstance();
        if (date != null) calendar.setTime(date);
        new DatePickerDialog(context, (picker, year, month, day) -> {
            calendar.set(year, month, day);
            openTimePicker(calendar);
        }, calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)).show();
    }

    private void openTimePicker(Calendar calendar) {
        new TimePickerDialog(context, (picker, hour, minute) -> {
            calendar.set(Calendar.HOUR_OF_DAY, hour);
            calendar.set(Calendar.MINUTE, minute);
            calendar.set(Calendar.SECOND, 0);
            calendar.set(Calendar.MILLISECOND, 0);
            setDate(calendar.getTime());
        }, calendar.get(Calendar.HOUR_OF_DAY), calendar.get(Calendar.MINUTE), true).show();
    }
}
