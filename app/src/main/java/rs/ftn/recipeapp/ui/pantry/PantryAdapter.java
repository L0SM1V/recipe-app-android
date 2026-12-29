package rs.ftn.recipeapp.ui.pantry;

import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.color.MaterialColors;

import java.util.ArrayList;
import java.util.List;

import rs.ftn.recipeapp.R;
import rs.ftn.recipeapp.data.local.PantryItem;
import rs.ftn.recipeapp.domain.PantryRules;

public class PantryAdapter extends RecyclerView.Adapter<PantryAdapter.Holder> {
    public interface Listener {
        void onEdit(PantryItem item);
        void onDelete(PantryItem item);
    }

    private final Listener listener;
    private List<PantryItem> items = new ArrayList<>();

    public PantryAdapter(Listener listener) {
        this.listener = listener;
    }

    public void setItems(List<PantryItem> newItems) {
        items = newItems;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Holder(LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_pantry, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        PantryItem item = items.get(position);
        holder.name.setText(item.name);
        if (item.branded) {
            holder.name.setTextColor(ContextCompat.getColor(holder.name.getContext(),
                    R.color.branded_ingredient));
        } else {
            holder.name.setTextColor(holder.defaultColor);
        }

        List<String> details = new ArrayList<>();
        if (item.brand != null) details.add(item.brand);
        if (item.quantity != null) {
            details.add(PantryRules.formatQuantity(item.quantity)
                    + (item.unit == null ? "" : " " + item.unit));
        }
        holder.details.setText(android.text.TextUtils.join(" · ", details));
        holder.details.setVisibility(details.isEmpty() ? View.GONE : View.VISIBLE);
        bindExpiry(holder.expiry, item.expiryDate);

        holder.edit.setOnClickListener(v -> listener.onEdit(item));
        holder.delete.setOnClickListener(v -> listener.onDelete(item));
    }

    private void bindExpiry(TextView view, Long expiryDate) {
        view.setVisibility(expiryDate == null ? View.GONE : View.VISIBLE);
        if (expiryDate == null) return;
        long now = System.currentTimeMillis();
        boolean expired = PantryRules.isExpired(expiryDate, now);
        boolean warn = expiryDate <= PantryRules.warningLimit(now);
        view.setText(view.getContext().getString(expired ? R.string.expired_on : R.string.expires_on,
                PantryRules.formatDate(expiryDate)));
        view.setTextColor(MaterialColors.getColor(view, warn
                ? androidx.appcompat.R.attr.colorError : android.R.attr.textColorSecondary));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class Holder extends RecyclerView.ViewHolder {
        final TextView name;
        final TextView details;
        final TextView expiry;
        final View edit;
        final View delete;
        final ColorStateList defaultColor;

        Holder(View view) {
            super(view);
            name = view.findViewById(R.id.name);
            details = view.findViewById(R.id.details);
            expiry = view.findViewById(R.id.expiry);
            edit = view.findViewById(R.id.edit);
            delete = view.findViewById(R.id.delete);
            defaultColor = name.getTextColors();
        }
    }
}
