package rs.ftn.recipeapp.data.model;

import com.google.firebase.firestore.ServerTimestamp;

import java.util.Date;

public class Rating {
    public String userId;
    public int value;
    @ServerTimestamp public Date updatedAt;
}