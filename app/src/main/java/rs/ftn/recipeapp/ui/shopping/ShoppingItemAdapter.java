package rs.ftn.recipeapp.ui.shopping;

import android.content.res.ColorStateList;
import android.graphics.Paint;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import rs.ftn.recipeapp.R;
import rs.ftn.recipeapp.data.model.ShoppingItem;
import rs.ftn.recipeapp.data.model.ShoppingList;
import rs.ftn.recipeapp.domain.PantryRules;

public class ShoppingItemAdapter extends RecyclerView.Adapter<ShoppingItemAdapter.Holder> {
    public interface Listener {
        void onBought(ShoppingItem item, boolean bought);
        void onEdit(ShoppingItem item);
        void onDelete(ShoppingItem item);
    }

    private final Listener listener;
    private ShoppingList list = new ShoppingList();

    public ShoppingItemAdapter(Listener listener) {
        this.listener = listener;
    }

    public void setList(ShoppingList newList) {
        list = newList;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Holder(LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_shopping_item, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        ShoppingItem item = list.items.get(position);
        String amount = item.quantity == null ? ""
                : " – " + PantryRules.formatQuantity(item.quantity)
                + (item.unit == null ? "" : " " + item.unit);
        holder.name.setText(item.name + amount);
        if (item.branded) {
            holder.name.setTextColor(ContextCompat.getColor(holder.name.getContext(),
                    R.color.branded_ingredient));
        } else {
            holder.name.setTextColor(holder.defaultColor);
        }
        int flags = holder.name.getPaintFlags();
        holder.name.setPaintFlags(item.bought ? flags | Paint.STRIKE_THRU_TEXT_FLAG
                : flags & ~Paint.STRIKE_THRU_TEXT_FLAG);

        holder.bought.setChecked(item.bought);
        holder.bought.setEnabled(!list.archived);
        holder.bought.setOnClickListener(v -> listener.onBought(item, holder.bought.isChecked()));
        int actions = list.archived ? View.GONE : View.VISIBLE;
        holder.edit.setVisibility(actions);
        holder.delete.setVisibility(actions);
        holder.edit.setOnClickListener(v -> listener.onEdit(item));
        holder.delete.setOnClickListener(v -> listener.onDelete(item));
    }

    @Override
    public int getItemCount() {
        return list.items.size();
    }

    static class Holder extends RecyclerView.ViewHolder {
        final CheckBox bought;
        final TextView name;
        final View edit;
        final View delete;
        final ColorStateList defaultColor;

        Holder(View view) {
            super(view);
            bought = view.findViewById(R.id.bought);
            name = view.findViewById(R.id.name);
            edit = view.findViewById(R.id.edit);
            delete = view.findViewById(R.id.delete);
            defaultColor = name.getTextColors();
        }
    }
}
