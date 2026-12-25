package rs.ftn.recipeapp.ui.map;

import android.graphics.Bitmap;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Function;

import rs.ftn.recipeapp.R;
import rs.ftn.recipeapp.data.model.Recipe;
import rs.ftn.recipeapp.data.repository.DataCallback;
import rs.ftn.recipeapp.data.repository.ImageRepository;

public class MapRecipeAdapter extends RecyclerView.Adapter<MapRecipeAdapter.Holder> {
    private final ImageRepository images = new ImageRepository();
    private final Function<Recipe, String> info;
    private final Consumer<Recipe> onClick;
    private List<Recipe> items = new ArrayList<>();

    public MapRecipeAdapter(Function<Recipe, String> info, Consumer<Recipe> onClick) {
        this.info = info;
        this.onClick = onClick;
    }

    public void setItems(List<Recipe> newItems) {
        items = newItems;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Holder(LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_map_recipe, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder h, int position) {
        Recipe recipe = items.get(position);
        h.title.setText(recipe.title);
        h.info.setText(info.apply(recipe));
        h.itemView.setOnClickListener(v -> onClick.accept(recipe));
        h.photo.setImageResource(R.mipmap.ic_launcher);
        h.photo.setTag(recipe.mainImageId);
        if (recipe.mainImageId == null) return;
        String id = recipe.mainImageId;
        images.load(id, new DataCallback<Bitmap>() {
            @Override
            public void onSuccess(Bitmap bitmap) {
                if (Objects.equals(h.photo.getTag(), id)) h.photo.setImageBitmap(bitmap);
            }

            @Override
            public void onError(Exception e) { Log.w("Map", "Image failed", e); }
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class Holder extends RecyclerView.ViewHolder {
        final ImageView photo;
        final TextView title, info;

        Holder(View view) {
            super(view);
            photo = view.findViewById(R.id.photo);
            title = view.findViewById(R.id.title);
            info = view.findViewById(R.id.info);
        }
    }
}