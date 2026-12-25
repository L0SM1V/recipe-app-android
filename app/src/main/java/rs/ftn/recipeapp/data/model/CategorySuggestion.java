package rs.ftn.recipeapp.data.model;

import com.google.firebase.firestore.DocumentId;
import com.google.firebase.firestore.ServerTimestamp;

import java.util.Date;

public class CategorySuggestion {
    public static final String PENDING = "PENDING";
    public static final String ACCEPTED = "ACCEPTED";
    public static final String REJECTED = "REJECTED";
    public static final String CHANGED = "CHANGED";

    @DocumentId public String id;
    public String userId;
    public String ingredientId;
    public String ingredientName;
    public String proposedName;
    public String explanation;
    public String status = PENDING;
    public String finalCategoryName;
    public String adminComment;
    @ServerTimestamp public Date createdAt;
}