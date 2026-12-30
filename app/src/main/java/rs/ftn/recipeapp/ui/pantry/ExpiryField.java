package rs.ftn.recipeapp.ui.pantry;

import android.app.DatePickerDialog;
import android.content.Context;
import android.view.View;
import android.widget.Button;

import androidx.annotation.Nullable;

import java.util.Calendar;

import rs.ftn.recipeapp.R;
import rs.ftn.recipeapp.domain.PantryRules;

class ExpiryField {
    private final Button pick;
    private final View clear;
    private Long date;

    ExpiryField(View form, @Nullable Long initial) {
        pick = form.findViewById(R.id.expiry);
        clear = form.findViewById(R.id.clear_expiry);
        pick.setOnClickListener(v -> openPicker());
        clear.setOnClickListener(v -> setDate(null));
        setDate(initial);
    }

    @Nullable
    Long getDate() { return date; }

    private void setDate(@Nullable Long value) {
        date = value;
        Context context = pick.getContext();
        pick.setText(value == null ? context.getString(R.string.pick_expiry)
                : context.getString(R.string.expires_on, PantryRules.formatDate(value)));
        clear.setVisibility(value == null ? View.GONE : View.VISIBLE);
    }

    private void openPicker() {
        Calendar start = Calendar.getInstance();
        if (date != null) start.setTimeInMillis(date);
        new DatePickerDialog(pick.getContext(), (picker, year, month, day) -> {
            Calendar picked = Calendar.getInstance();
            picked.set(year, month, day);
            setDate(PantryRules.startOfDay(picked.getTimeInMillis()));
        }, start.get(Calendar.YEAR), start.get(Calendar.MONTH),
                start.get(Calendar.DAY_OF_MONTH)).show();
    }
}
