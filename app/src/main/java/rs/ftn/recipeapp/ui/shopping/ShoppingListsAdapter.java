package rs.ftn.recipeapp.ui.shopping;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import rs.ftn.recipeapp.R;
import rs.ftn.recipeapp.data.model.ShoppingList;
import rs.ftn.recipeapp.domain.PantryRules;
import rs.ftn.recipeapp.domain.ShoppingRules;

public class ShoppingListsAdapter extends RecyclerView.Adapter<ShoppingListsAdapter.Holder> {
    private final Consumer<ShoppingList> onClick;
    private List<ShoppingList> items = new ArrayList<>();

    public ShoppingListsAdapter(Consumer<ShoppingList> onClick) {
        this.onClick = onClick;
    }

    public void setItems(List<ShoppingList> newItems) {
        items = newItems;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Holder(LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_shopping_list, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        ShoppingList list = items.get(position);
        holder.name.setText(list.name);
        holder.info.setText(describe(holder.info.getContext(), list));
        holder.itemView.setOnClickListener(v -> onClick.accept(list));
    }

    static String describe(Context context, ShoppingList list) {
        List<String> lines = new ArrayList<>();
        lines.add(context.getString(R.string.bought_count,
                ShoppingRules.boughtCount(list), list.items.size())
                + (list.permanent ? " · " + context.getString(R.string.permanent_list) : ""));
        if (list.createdAt != null) {
            lines.add(context.getString(R.string.created_on,
                    PantryRules.formatDate(list.createdAt.getTime())));
        }
        if (list.archived && list.archivedAt != null) {
            lines.add(context.getString(R.string.archived_on,
                    PantryRules.formatDate(list.archivedAt.getTime())));
        } else if (list.shoppingAt != null) {
            lines.add(context.getString(R.string.planned_for,
                    ShoppingRules.formatDateTime(list.shoppingAt)));
        }
        return android.text.TextUtils.join("\n", lines);
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class Holder extends RecyclerView.ViewHolder {
        final TextView name;
        final TextView info;

        Holder(View view) {
            super(view);
            name = view.findViewById(R.id.name);
            info = view.findViewById(R.id.info);
        }
    }
}
