package rs.ftn.recipeapp.ui.map;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import org.osmdroid.config.Configuration;
import org.osmdroid.events.MapListener;
import org.osmdroid.events.ScrollEvent;
import org.osmdroid.events.ZoomEvent;
import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Marker;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import rs.ftn.recipeapp.R;
import rs.ftn.recipeapp.data.model.GeoPlace;
import rs.ftn.recipeapp.data.model.Recipe;
import rs.ftn.recipeapp.domain.MapClusterer;

public class MapFragment extends Fragment {
    private MapView map;
    private List<Recipe> recipes = new ArrayList<>();
    private MapClusterer.Source source = MapClusterer.Source.ORIGIN;
    private MapClusterer.Level level;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle state) {
        Context context = requireContext().getApplicationContext();
        Configuration.getInstance().load(context,
                context.getSharedPreferences("osmdroid", Context.MODE_PRIVATE));
        Configuration.getInstance().setUserAgentValue(context.getPackageName());
        return inflater.inflate(R.layout.fragment_map, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, Bundle state) {
        map = view.findViewById(R.id.map);
        map.setTileSource(TileSourceFactory.MAPNIK);
        map.setMultiTouchControls(true);
        map.setMinZoomLevel(3.0);
        map.getController().setZoom(4.0);
        map.getController().setCenter(new GeoPoint(45.0, 18.0));
        level = MapClusterer.levelFor(4.0);

        MaterialButtonToggleGroup toggle = view.findViewById(R.id.source);
        toggle.check(R.id.source_origin);
        toggle.addOnButtonCheckedListener((group, id, checked) -> {
            if (!checked) return;
            source = id == R.id.source_origin
                    ? MapClusterer.Source.ORIGIN : MapClusterer.Source.AUTHOR;
            draw();
        });

        map.addMapListener(new MapListener() {
            @Override
            public boolean onScroll(ScrollEvent event) { return false; }

            @Override
            public boolean onZoom(ZoomEvent event) {
                MapClusterer.Level next = MapClusterer.levelFor(event.getZoomLevel());
                if (next != level) {
                    level = next;
                    map.post(() -> draw());
                }
                return false;
            }
        });

        new ViewModelProvider(this).get(MapViewModel.class).getRecipes()
                .observe(getViewLifecycleOwner(), data -> {
                    recipes = data;
                    draw();
                });
    }

    private void draw() {
        if (map == null) return;
        map.getOverlays().clear();
        for (MapClusterer.Cluster cluster : MapClusterer.cluster(recipes, source, level)) {
            Marker marker = new Marker(map);
            marker.setPosition(new GeoPoint(cluster.latitude, cluster.longitude));
            marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER);
            marker.setIcon(bubble(level == MapClusterer.Level.RECIPE
                    ? cluster.label : cluster.label + " – " + cluster.recipes.size()));
            marker.setOnMarkerClickListener((m, v) -> {
                if (level == MapClusterer.Level.RECIPE) {
                    showRecipe(cluster.recipes.get(0));
                } else {
                    double zoom = level == MapClusterer.Level.COUNTRY ? 6.5 : 10.0;
                    map.getController().animateTo(m.getPosition(), zoom, 600L);
                }
                return true;
            });
            map.getOverlays().add(marker);
        }
        map.invalidate();
    }

    private Drawable bubble(String text) {
        float density = getResources().getDisplayMetrics().density;
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setTextSize(14 * density);
        float padding = 10 * density;
        int width = (int) (paint.measureText(text) + 2 * padding);
        int height = (int) (32 * density);
        Bitmap bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        paint.setColor(ContextCompat.getColor(requireContext(), R.color.primary));
        canvas.drawRoundRect(0, 0, width, height, height / 2f, height / 2f, paint);
        paint.setColor(Color.WHITE);
        canvas.drawText(text, padding, height / 2f - (paint.ascent() + paint.descent()) / 2, paint);
        return new BitmapDrawable(getResources(), bitmap);
    }

    // Kada stranica recepta bude gotova, ovdje se otvara.
    private void showRecipe(Recipe recipe) {
        GeoPlace place = MapClusterer.placeOf(recipe, source);
        String location = place.city != null ? place.city + ", " + place.country : place.country;
        String rating = recipe.ratingCount > 0
                ? String.format(Locale.getDefault(), "%.1f", recipe.ratingAverage) : "–";
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(recipe.title)
                .setMessage(getString(R.string.recipe_details, recipe.authorName, location, rating))
                .setPositiveButton(R.string.close, null)
                .show();
    }

    @Override
    public void onResume() {
        super.onResume();
        map.onResume();
    }

    @Override
    public void onPause() {
        map.onPause();
        super.onPause();
    }

    @Override
    public void onDestroyView() {
        map.onDetach();
        map = null;
        super.onDestroyView();
    }
}