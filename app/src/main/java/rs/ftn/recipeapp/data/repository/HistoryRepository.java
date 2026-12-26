package rs.ftn.recipeapp.data.repository;

import android.content.Context;

import com.google.firebase.firestore.FirebaseFirestore;

import java.util.Date;
import java.util.HashMap;
import java.util.Map;

import rs.ftn.recipeapp.domain.SessionManager;

/** Istorija korisnika. Za goste se nista ne upisuje. */
public class HistoryRepository {
    public static final String VIEWED = "viewHistory";
    public static final String COOKED = "cookHistory";

    public void recordViewed(Context context, String recipeId) {
        record(context, VIEWED, recipeId);
    }

    public void recordCooked(Context context, String recipeId) {
        record(context, COOKED, recipeId);
    }

    private void record(Context context, String history, String recipeId) {
        String userId = SessionManager.getUserId(context);
        if (userId == null) return;
        Map<String, Object> data = new HashMap<>();
        data.put("at", new Date());
        FirebaseFirestore.getInstance().collection(Collections.USERS).document(userId)
                .collection(history).document(recipeId).set(data);
    }
}