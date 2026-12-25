package rs.ftn.recipeapp.data.model;

import com.google.firebase.firestore.DocumentId;
import com.google.firebase.firestore.ServerTimestamp;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

public class Recipe {
    @DocumentId public String id;
    public String title;
    public String authorId;
    public String authorName;
    public String mealTypeId;
    public String dishTypeId;
    public List<String> dietTypeIds = new ArrayList<>();
    public List<String> allergenIds = new ArrayList<>();
    public int servings;
    public int totalTimeMinutes;
    public String mainImageId;
    public List<String> imageIds = new ArrayList<>();
    public String videoUrl;
    public String story;
    public GeoPlace authorRegion;
    public GeoPlace origin;
    public List<RecipeIngredient> ingredients = new ArrayList<>();
    public List<RecipeStep> steps = new ArrayList<>();
    public String originalRecipeId;
    public String originalTitle;
    public String modificationNote;
    public double ratingAverage;
    public int ratingCount;
    @ServerTimestamp public Date createdAt;
}