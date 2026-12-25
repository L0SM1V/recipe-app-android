package rs.ftn.recipeapp.data.repository;

import android.content.Context;
import android.location.Address;
import android.location.Geocoder;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

public class PlaceGeocoder {
    private final Geocoder geocoder;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler main = new Handler(Looper.getMainLooper());
    private final Map<String, double[]> cache = new HashMap<>();

    public PlaceGeocoder(Context context) {
        geocoder = new Geocoder(context.getApplicationContext());
    }

    /** Rezultat je {sirina, duzina} ili null ako mjesto nije pronadjeno. */
    @SuppressWarnings("deprecation")
    public void find(String name, Consumer<double[]> result) {
        executor.execute(() -> {
            double[] point = cache.get(name);
            if (point == null) {
                try {
                    List<Address> found = geocoder.getFromLocationName(name, 1);
                    if (found != null && !found.isEmpty()) {
                        point = new double[]{found.get(0).getLatitude(), found.get(0).getLongitude()};
                        cache.put(name, point);
                    }
                } catch (IOException e) {
                    Log.w("Geocoder", "Lookup failed: " + name, e);
                }
            }
            double[] answer = point;
            main.post(() -> result.accept(answer));
        });
    }

    public void close() {
        executor.shutdown();
    }
}