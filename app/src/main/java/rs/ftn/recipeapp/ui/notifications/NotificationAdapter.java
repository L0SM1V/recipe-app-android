package rs.ftn.recipeapp.ui.notifications;

import android.graphics.Typeface;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import rs.ftn.recipeapp.R;
import rs.ftn.recipeapp.data.model.AppNotification;

public class NotificationAdapter extends RecyclerView.Adapter<NotificationAdapter.Holder> {
    public interface Listener {
        void onOpen(AppNotification notification);
        void onToggle(AppNotification notification);
    }

    private final Listener listener;
    private final SimpleDateFormat format =
            new SimpleDateFormat("dd.MM.yyyy. HH:mm", Locale.ROOT);
    private List<AppNotification> items = new ArrayList<>();

    public NotificationAdapter(Listener listener) {
        this.listener = listener;
    }

    public void setItems(List<AppNotification> newItems) {
        items = newItems;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Holder(LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_notification, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder h, int position) {
        AppNotification n = items.get(position);
        h.title.setText(n.read ? n.title : "● " + n.title);
        h.title.setTypeface(null, n.read ? Typeface.NORMAL : Typeface.BOLD);
        h.message.setText(n.message);
        h.date.setText(n.createdAt == null ? "" : format.format(n.createdAt));
        h.toggle.setText(n.read ? R.string.mark_unread : R.string.mark_read);
        h.toggle.setOnClickListener(v -> listener.onToggle(n));
        h.itemView.setOnClickListener(v -> listener.onOpen(n));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class Holder extends RecyclerView.ViewHolder {
        final TextView title, message, date;
        final Button toggle;

        Holder(View view) {
            super(view);
            title = view.findViewById(R.id.title);
            message = view.findViewById(R.id.message);
            date = view.findViewById(R.id.date);
            toggle = view.findViewById(R.id.toggle);
        }
    }
}