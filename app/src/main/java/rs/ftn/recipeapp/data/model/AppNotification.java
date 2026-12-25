package rs.ftn.recipeapp.data.model;

import com.google.firebase.firestore.DocumentId;
import com.google.firebase.firestore.ServerTimestamp;

import java.util.Date;

public class AppNotification {
    @DocumentId public String id;
    public String userId;
    public String type;
    public String title;
    public String message;
    public String targetId;
    public boolean read;
    @ServerTimestamp public Date createdAt;
}