package rs.ftn.recipeapp.domain;

import java.util.ArrayList;
import java.util.List;

import rs.ftn.recipeapp.data.model.Ingredient;

public final class IngredientNames {
    private IngredientNames() {}

    public static String label(Ingredient i) {
        return i.branded && i.brand != null ? i.name + " (" + i.brand + ")" : i.name;
    }

    public static List<String> labels(List<Ingredient> ingredients) {
        List<String> result = new ArrayList<>();
        for (Ingredient i : ingredients) result.add(label(i));
        return result;
    }

    /** Vraca null ako namirnica nije na listi. */
    public static Ingredient find(List<Ingredient> ingredients, String label) {
        for (Ingredient i : ingredients) {
            if (label(i).equalsIgnoreCase(label.trim())) return i;
        }
        return null;
    }
}
