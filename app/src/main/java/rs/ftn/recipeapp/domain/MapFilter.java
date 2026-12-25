package rs.ftn.recipeapp.domain;

import java.util.ArrayList;
import java.util.List;

import rs.ftn.recipeapp.data.model.GeoPlace;
import rs.ftn.recipeapp.data.model.Recipe;

/** null znaci da filter nije ukljucen. */
public class MapFilter {
    public String dishTypeId;
    public String mealTypeId;
    public String country;
    public String region;
    public Integer minMinutes;
    public Integer maxMinutes;
    public Integer minRating;

    public List<Recipe> apply(List<Recipe> recipes, MapClusterer.Source source) {
        List<Recipe> result = new ArrayList<>();
        for (Recipe r : recipes) {
            GeoPlace place = MapClusterer.placeOf(r, source);
            if (dishTypeId != null && !dishTypeId.equals(r.dishTypeId)) continue;
            if (mealTypeId != null && !mealTypeId.equals(r.mealTypeId)) continue;
            if (country != null && (place == null || !country.equals(place.country))) continue;
            if (region != null && (place == null || !region.equals(place.region))) continue;
            if (minMinutes != null && r.totalTimeMinutes < minMinutes) continue;
            if (maxMinutes != null && r.totalTimeMinutes > maxMinutes) continue;
            if (minRating != null && (r.ratingCount == 0 || r.ratingAverage < minRating)) continue;
            result.add(r);
        }
        return result;
    }
}