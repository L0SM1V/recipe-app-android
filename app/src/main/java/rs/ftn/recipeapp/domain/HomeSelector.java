package rs.ftn.recipeapp.domain;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import rs.ftn.recipeapp.data.model.Recipe;
import rs.ftn.recipeapp.data.model.RecipeIngredient;

public final class HomeSelector {
    private static final int LIMIT = 20;

    private HomeSelector() {}

    public static List<Recipe> latest(List<Recipe> recipes) {
        List<Recipe> result = new ArrayList<>(recipes);
        result.sort((a, b) -> Long.compare(time(b), time(a)));
        return limit(result);
    }

    public static List<Recipe> popular(List<Recipe> recipes, Map<String, List<Integer>> ratings) {
        List<Recipe> result = new ArrayList<>();
        for (Recipe r : recipes) {
            if (ratings.containsKey(r.id)) result.add(r);
        }
        result.sort((a, b) -> {
            int byAverage = Double.compare(average(ratings.get(b.id)), average(ratings.get(a.id)));
            return byAverage != 0 ? byAverage
                    : ratings.get(b.id).size() - ratings.get(a.id).size();
        });
        return limit(result);
    }

    public static List<Recipe> inOrder(List<Recipe> recipes, List<String> ids) {
        Map<String, Recipe> byId = new HashMap<>();
        for (Recipe r : recipes) byId.put(r.id, r);
        List<Recipe> result = new ArrayList<>();
        for (String id : ids) {
            if (byId.containsKey(id)) result.add(byId.get(id));
        }
        return result;
    }

    /** Recepti za koje korisnik posjeduje sve namirnice. */
    public static List<Recipe> cookable(List<Recipe> recipes, Set<String> pantry) {
        List<Recipe> result = new ArrayList<>();
        for (Recipe r : recipes) {
            boolean all = !r.ingredients.isEmpty();
            for (RecipeIngredient i : r.ingredients) {
                if (!pantry.contains(i.ingredientId)) all = false;
            }
            if (all) result.add(r);
        }
        return result;
    }

    private static double average(List<Integer> values) {
        double sum = 0;
        for (int value : values) sum += value;
        return sum / values.size();
    }

    private static long time(Recipe r) {
        return r.createdAt == null ? Long.MAX_VALUE : r.createdAt.getTime();
    }

    private static List<Recipe> limit(List<Recipe> list) {
        return list.size() > LIMIT ? new ArrayList<>(list.subList(0, LIMIT)) : list;
    }
}