package rs.ftn.recipeapp.ui.admin;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

import rs.ftn.recipeapp.R;
import rs.ftn.recipeapp.data.model.ReferenceItem;

public class ReferenceAdapter extends RecyclerView.Adapter<ReferenceAdapter.Holder> {
    public interface Listener {
        void onEdit(ReferenceItem item);
        void onDelete(ReferenceItem item);
    }

    private final Listener listener;
    private List<ReferenceItem> items = new ArrayList<>();

    public ReferenceAdapter(Listener listener) {
        this.listener = listener;
    }

    public void setItems(List<ReferenceItem> newItems) {
        items = newItems;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Holder(LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_reference, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        ReferenceItem item = items.get(position);
        holder.name.setText(item.name);
        holder.edit.setOnClickListener(v -> listener.onEdit(item));
        holder.delete.setOnClickListener(v -> listener.onDelete(item));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class Holder extends RecyclerView.ViewHolder {
        final TextView name;
        final View edit;
        final View delete;

        Holder(View view) {
            super(view);
            name = view.findViewById(R.id.name);
            edit = view.findViewById(R.id.edit);
            delete = view.findViewById(R.id.delete);
        }
    }
}