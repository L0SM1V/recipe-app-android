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
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import org.osmdroid.config.Configuration;
import org.osmdroid.events.DelayedMapListener;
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
import java.util.TreeSet;

import rs.ftn.recipeapp.R;
import rs.ftn.recipeapp.data.model.GeoPlace;
import rs.ftn.recipeapp.data.model.Recipe;
import rs.ftn.recipeapp.data.model.ReferenceItem;
import rs.ftn.recipeapp.domain.MapClusterer;
import rs.ftn.recipeapp.domain.MapFilter;

public class MapFragment extends Fragment {
    private MapView map;
    private RecyclerView list;
    private MapRecipeAdapter adapter;
    private MapViewModel viewModel;
    private List<Recipe> visible = new ArrayList<>();
    private MapClusterer.Source source = MapClusterer.Source.ORIGIN;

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
        source = MapClusterer.Source.ORIGIN;
        map = view.findViewById(R.id.map);
        map.setTileSource(TileSourceFactory.MAPNIK);
        map.setMultiTouchControls(true);
        map.setMinZoomLevel(3.0);
        map.getController().setZoom(4.0);
        map.getController().setCenter(new GeoPoint(45.0, 18.0));

        adapter = new MapRecipeAdapter(this::describe, this::showRecipe);
        list = view.findViewById(R.id.list);
        list.setLayoutManager(new LinearLayoutManager(requireContext()));
        list.setAdapter(adapter);

        MaterialButtonToggleGroup toggle = view.findViewById(R.id.source);
        toggle.check(R.id.source_origin);
        toggle.addOnButtonCheckedListener((group, id, checked) -> {
            if (!checked) return;
            source = id == R.id.source_origin
                    ? MapClusterer.Source.ORIGIN : MapClusterer.Source.AUTHOR;
            draw();
        });

        map.addMapListener(new DelayedMapListener(new MapListener() {
            @Override
            public boolean onScroll(ScrollEvent event) {
                draw();
                return false;
            }

            @Override
            public boolean onZoom(ZoomEvent event) {
                draw();
                return false;
            }
        }, 200));

        EditText search = view.findViewById(R.id.search);
        search.setOnEditorActionListener((v, action, event) -> {
            search(v.getText().toString().trim());
            return true;
        });
        view.findViewById(R.id.filters).setOnClickListener(v -> showFilters());

        viewModel = new ViewModelProvider(this).get(MapViewModel.class);
        viewModel.getRecipes().observe(getViewLifecycleOwner(), data -> draw());
    }

    private void draw() {
        if (map == null || viewModel == null) return;
        MapClusterer.Level level = MapClusterer.levelFor(map.getZoomLevelDouble());
        List<Recipe> filtered = viewModel.filter.apply(viewModel.getRecipes().getValue(), source);
        map.getOverlays().clear();
        visible = new ArrayList<>();
        for (MapClusterer.Cluster cluster : MapClusterer.cluster(filtered, source, level)) {
            GeoPoint position = new GeoPoint(cluster.latitude, cluster.longitude);
            Marker marker = new Marker(map);
            marker.setPosition(position);
            marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER);
            marker.setIcon(bubble(level == MapClusterer.Level.RECIPE
                    ? cluster.label : cluster.label + " – " + cluster.recipes.size()));
            marker.setOnMarkerClickListener((m, v) -> {
                if (level == MapClusterer.Level.RECIPE) {
                    showRecipe(cluster.recipes.get(0));
                } else {
                    double zoom = level == MapClusterer.Level.COUNTRY ? 6.5 : 10.0;
                    map.getController().animateTo(position, zoom, 600L);
                }
                return true;
            });
            map.getOverlays().add(marker);
            if (level == MapClusterer.Level.RECIPE && map.getBoundingBox().contains(position)) {
                visible.addAll(cluster.recipes);
            }
        }
        adapter.setItems(visible);
        list.setVisibility(visible.isEmpty() ? View.GONE : View.VISIBLE);
        map.invalidate();
    }

    private void search(String query) {
        if (query.isEmpty()) return;
        // prvo medju mjestima iz recepata, zatim preko geokodera
        for (Recipe r : viewModel.getRecipes().getValue()) {
            GeoPlace p = MapClusterer.placeOf(r, source);
            if (p == null || p.latitude == null) continue;
            boolean country = query.equalsIgnoreCase(p.country);
            if (country || query.equalsIgnoreCase(p.region)) {
                map.getController().animateTo(new GeoPoint(p.latitude, p.longitude),
                        country ? 6.5 : 9.0, 600L);
                return;
            }
        }
        viewModel.getGeocoder().find(query, point -> {
            if (map == null) return;
            if (point == null) {
                Toast.makeText(requireContext(), R.string.place_not_found, Toast.LENGTH_SHORT).show();
            } else {
                map.getController().animateTo(new GeoPoint(point[0], point[1]), 7.0, 600L);
            }
        });
    }

    private String placeText(Recipe recipe) {
        GeoPlace p = MapClusterer.placeOf(recipe, source);
        if (p == null) return "–";
        return p.city != null ? p.city + ", " + p.country : p.country;
    }

    private String ratingText(Recipe recipe) {
        return recipe.ratingCount > 0
                ? String.format(Locale.getDefault(), "%.1f", recipe.ratingAverage) : "–";
    }

    private String describe(Recipe recipe) {
        String dish = viewModel.dishTypes.get(recipe.dishTypeId);
        String text = recipe.authorName + (dish == null ? "" : " · " + dish)
                + "\n" + placeText(recipe);
        return recipe.ratingCount > 0 ? text + " · ★ " + ratingText(recipe) : text;
    }

    // Kada stranica recepta bude gotova, ovdje se otvara.
    private void showRecipe(Recipe recipe) {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(recipe.title)
                .setMessage(getString(R.string.recipe_details,
                        recipe.authorName, placeText(recipe), ratingText(recipe)))
                .setPositiveButton(R.string.close, null)
                .show();
    }

    private void showFilters() {
        View form = getLayoutInflater().inflate(R.layout.dialog_map_filter, null);
        MapFilter current = viewModel.filter;

        TreeSet<String> countries = new TreeSet<>();
        TreeSet<String> regions = new TreeSet<>();
        for (Recipe r : viewModel.getRecipes().getValue()) {
            GeoPlace p = MapClusterer.placeOf(r, source);
            if (p == null) continue;
            if (p.country != null) countries.add(p.country);
            if (p.region != null) regions.add(p.region);
        }
        List<String> countryList = new ArrayList<>(countries);
        List<String> regionList = new ArrayList<>(regions);
        List<String> ratings = new ArrayList<>();
        for (int i = 1; i <= 5; i++) ratings.add(String.valueOf(i));

        Spinner dish = fill(form, R.id.dish, names(viewModel.dishItems),
                ids(viewModel.dishItems).indexOf(current.dishTypeId));
        Spinner meal = fill(form, R.id.meal, names(viewModel.mealItems),
                ids(viewModel.mealItems).indexOf(current.mealTypeId));
        Spinner country = fill(form, R.id.country, countryList, countryList.indexOf(current.country));
        Spinner region = fill(form, R.id.region, regionList, regionList.indexOf(current.region));
        Spinner rating = fill(form, R.id.rating, ratings,
                current.minRating == null ? -1 : current.minRating - 1);
        EditText min = form.findViewById(R.id.min);
        EditText max = form.findViewById(R.id.max);
        if (current.minMinutes != null) min.setText(String.valueOf(current.minMinutes));
        if (current.maxMinutes != null) max.setText(String.valueOf(current.maxMinutes));

        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.filters)
                .setView(form)
                .setPositiveButton(R.string.apply, (d, w) -> {
                    MapFilter f = new MapFilter();
                    f.dishTypeId = selected(dish, ids(viewModel.dishItems));
                    f.mealTypeId = selected(meal, ids(viewModel.mealItems));
                    f.country = selected(country, countryList);
                    f.region = selected(region, regionList);
                    f.minRating = number(selected(rating, ratings));
                    f.minMinutes = number(min.getText().toString());
                    f.maxMinutes = number(max.getText().toString());
                    viewModel.filter = f;
                    draw();
                })
                .setNeutralButton(R.string.clear, (d, w) -> {
                    viewModel.filter = new MapFilter();
                    draw();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    // prva stavka svakog spinnera je "Sve"
    private Spinner fill(View form, int id, List<String> values, int selectedIndex) {
        List<String> rows = new ArrayList<>();
        rows.add(getString(R.string.all));
        rows.addAll(values);
        Spinner spinner = form.findViewById(id);
        spinner.setAdapter(new ArrayAdapter<>(requireContext(),
                android.R.layout.simple_spinner_dropdown_item, rows));
        spinner.setSelection(selectedIndex + 1);
        return spinner;
    }

    private static String selected(Spinner spinner, List<String> values) {
        int index = spinner.getSelectedItemPosition() - 1;
        return index < 0 ? null : values.get(index);
    }

    private static Integer number(String text) {
        return text == null || text.isEmpty() ? null : Integer.valueOf(text);
    }

    private static List<String> names(List<ReferenceItem> items) {
        List<String> result = new ArrayList<>();
        for (ReferenceItem item : items) result.add(item.name);
        return result;
    }

    private static List<String> ids(List<ReferenceItem> items) {
        List<String> result = new ArrayList<>();
        for (ReferenceItem item : items) result.add(item.id);
        return result;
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