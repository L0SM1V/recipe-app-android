package rs.ftn.recipeapp.data.model;

import java.util.ArrayList;
import java.util.List;

public class RecipeStep {
    public String title;
    public String description;
    public List<String> imageIds = new ArrayList<>();
    public PreparationType type;
    public Integer durationMinutes;
}