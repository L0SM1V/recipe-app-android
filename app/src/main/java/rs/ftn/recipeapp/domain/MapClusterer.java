package rs.ftn.recipeapp.domain;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import rs.ftn.recipeapp.data.model.GeoPlace;
import rs.ftn.recipeapp.data.model.Recipe;

public final class MapClusterer {
    public enum Level { COUNTRY, REGION, RECIPE }

    public enum Source { ORIGIN, AUTHOR }

    public static class Cluster {
        public String label;
        public double latitude;
        public double longitude;
        public final List<Recipe> recipes = new ArrayList<>();
    }

    private MapClusterer() {}

    public static Level levelFor(double zoom) {
        if (zoom < 5.5) return Level.COUNTRY;
        return zoom < 8.5 ? Level.REGION : Level.RECIPE;
    }

    public static GeoPlace placeOf(Recipe recipe, Source source) {
        return source == Source.ORIGIN ? recipe.origin : recipe.authorRegion;
    }

    public static List<Cluster> cluster(List<Recipe> recipes, Source source, Level level) {
        Map<String, Cluster> groups = new LinkedHashMap<>();
        Map<String, Integer> samePoint = new LinkedHashMap<>();
        for (Recipe recipe : recipes) {
            GeoPlace place = placeOf(recipe, source);
            if (place == null || place.country == null
                    || place.latitude == null || place.longitude == null) continue;
            String region = place.region != null ? place.region : place.country;
            String key;
            String label;
            if (level == Level.COUNTRY) {
                key = place.country;
                label = place.country;
            } else if (level == Level.REGION) {
                key = place.country + "|" + region;
                label = region;
            } else {
                key = recipe.id;
                label = recipe.title;
            }
            Cluster cluster = groups.get(key);
            if (cluster == null) {
                cluster = new Cluster();
                cluster.label = label;
                groups.put(key, cluster);
            }
            double latitude = place.latitude;
            if (level == Level.RECIPE) {
                // recepti sa istim koordinatama ne smiju se preklopiti
                String point = place.latitude + "," + place.longitude;
                int index = samePoint.containsKey(point) ? samePoint.get(point) : 0;
                samePoint.put(point, index + 1);
                latitude += index * 0.03;
            }
            // tekuci prosjek koordinata grupe
            int count = cluster.recipes.size();
            cluster.latitude = (cluster.latitude * count + latitude) / (count + 1);
            cluster.longitude = (cluster.longitude * count + place.longitude) / (count + 1);
            cluster.recipes.add(recipe);
        }
        return new ArrayList<>(groups.values());
    }
}