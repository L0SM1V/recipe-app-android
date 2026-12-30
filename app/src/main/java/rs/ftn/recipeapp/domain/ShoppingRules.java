package rs.ftn.recipeapp.domain;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

import rs.ftn.recipeapp.data.model.ShoppingItem;
import rs.ftn.recipeapp.data.model.ShoppingList;

public final class ShoppingRules {
    private ShoppingRules() {}

    public static int boughtCount(ShoppingList list) {
        int count = 0;
        for (ShoppingItem item : list.items) {
            if (item.bought) count++;
        }
        return count;
    }

    public static boolean isFinished(ShoppingList list) {
        return !list.items.isEmpty() && boughtCount(list) == list.items.size();
    }

    public static boolean shouldArchive(ShoppingList list) {
        return !list.archived && !list.permanent && isFinished(list);
    }

    /** Ista nekupljena namirnica u istoj jedinici se sabira. */
    public static void add(ShoppingList list, ShoppingItem added) {
        for (ShoppingItem item : list.items) {
            if (item.bought || !item.ingredientId.equals(added.ingredientId)
                    || !Objects.equals(item.unit, added.unit)) continue;
            if (item.quantity != null && added.quantity != null) item.quantity += added.quantity;
            return;
        }
        list.items.add(added);
    }

    public static void reactivate(ShoppingList list, Date now) {
        // inace bi zavrsena lista odmah ponovo bila arhivirana
        if (isFinished(list)) {
            for (ShoppingItem item : list.items) item.bought = false;
        }
        if (list.shoppingAt != null && list.shoppingAt.before(now)) list.shoppingAt = null;
        list.archived = false;
        list.archivedAt = null;
    }

    public static List<ShoppingItem> copyItems(ShoppingList list) {
        List<ShoppingItem> result = new ArrayList<>();
        for (ShoppingItem item : list.items) {
            ShoppingItem copy = new ShoppingItem();
            copy.ingredientId = item.ingredientId;
            copy.name = item.name;
            copy.branded = item.branded;
            copy.quantity = item.quantity;
            copy.unit = item.unit;
            result.add(copy);
        }
        return result;
    }

    /** Aktivne po datumu kreiranja, arhivirane po datumu arhiviranja, od najnovije. */
    public static List<ShoppingList> select(List<ShoppingList> lists, boolean archived) {
        List<ShoppingList> result = new ArrayList<>();
        for (ShoppingList list : lists) {
            if (list.archived == archived) result.add(list);
        }
        result.sort((a, b) -> Long.compare(time(b), time(a)));
        return result;
    }

    public static String formatDateTime(Date date) {
        return new SimpleDateFormat("dd.MM.yyyy. HH:mm", Locale.ROOT).format(date);
    }

    private static long time(ShoppingList list) {
        Date date = list.archived ? list.archivedAt : list.createdAt;
        return date == null ? 0 : date.getTime();
    }
}
