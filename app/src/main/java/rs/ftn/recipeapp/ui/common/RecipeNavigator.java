package rs.ftn.recipeapp.ui.common;

import android.content.Context;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import rs.ftn.recipeapp.R;
import rs.ftn.recipeapp.data.model.Recipe;
import rs.ftn.recipeapp.data.repository.HistoryRepository;

/** PRIVREMENO: student 1 ovdje otvara stranicu recepta. */
public final class RecipeNavigator {
    private RecipeNavigator() {}

    public static void open(Context context, Recipe recipe, String details) {
        HistoryRepository history = new HistoryRepository();
        history.recordViewed(context, recipe.id);
        new MaterialAlertDialogBuilder(context)
                .setTitle(recipe.title)
                .setMessage(details)
                .setPositiveButton(R.string.close, null)
                .setNeutralButton(R.string.start_cooking_test,
                        (d, w) -> history.recordCooked(context, recipe.id))
                .show();
    }
}