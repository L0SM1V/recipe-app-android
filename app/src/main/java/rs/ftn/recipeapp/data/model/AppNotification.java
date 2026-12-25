package rs.ftn.recipeapp.data.model;

import com.google.firebase.firestore.DocumentId;
import com.google.firebase.firestore.ServerTimestamp;

import java.util.Date;

public class AppNotification {
    public static final String REPORT_STATUS = "REPORT_STATUS";
    public static final String NEW_REPORT = "NEW_REPORT";
    public static final String CATEGORY_SUGGESTION = "CATEGORY_SUGGESTION";
    public static final String INGREDIENT_EXPIRY = "INGREDIENT_EXPIRY";
    public static final String SHOPPING_REMINDER = "SHOPPING_REMINDER";
    public static final String TIMER_FINISHED = "TIMER_FINISHED";

    @DocumentId public String id;
    public String userId;
    public String type;
    public String title;
    public String message;
    public String targetId;
    public boolean read;
    public boolean delivered; // prikazana kao sistemska notifikacija
    @ServerTimestamp public Date createdAt;
}