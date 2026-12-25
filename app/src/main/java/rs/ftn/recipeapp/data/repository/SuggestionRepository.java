package rs.ftn.recipeapp.data.repository;

import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.WriteBatch;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import rs.ftn.recipeapp.data.model.AppNotification;
import rs.ftn.recipeapp.data.model.CategorySuggestion;
import rs.ftn.recipeapp.data.model.Ingredient;
import rs.ftn.recipeapp.data.model.ReferenceItem;

public class SuggestionRepository {
    private final FirebaseFirestore db = FirebaseFirestore.getInstance();
    private final NotificationRepository notifications = new NotificationRepository();

    public void getIngredients(DataCallback<List<Ingredient>> callback) {
        db.collection(Collections.INGREDIENTS).orderBy("name").get()
                .addOnSuccessListener(s -> callback.onSuccess(s.toObjects(Ingredient.class)))
                .addOnFailureListener(callback::onError);
    }

    public void submit(CategorySuggestion suggestion, DataCallback<Void> callback) {
        DocumentReference ref = db.collection(Collections.SUGGESTIONS).document();
        ref.set(suggestion).addOnFailureListener(callback::onError);
        notifications.sendToAdmins(AppNotification.CATEGORY_SUGGESTION, "Novi predlog kategorije",
                suggestion.ingredientName + ": " + suggestion.proposedName, ref.getId());
    }

    public ListenerRegistration listenPending(DataCallback<List<CategorySuggestion>> callback) {
        return db.collection(Collections.SUGGESTIONS)
                .whereEqualTo("status", CategorySuggestion.PENDING)
                .addSnapshotListener((snapshot, error) -> {
                    if (error != null) callback.onError(error);
                    else if (snapshot != null) {
                        callback.onSuccess(snapshot.toObjects(CategorySuggestion.class));
                    }
                });
    }

    /** categoryName se ignorise kod odbijanja. */
    public void resolve(CategorySuggestion s, String status, String categoryName, String comment,
                        List<ReferenceItem> categories, DataCallback<Void> callback) {
        WriteBatch batch = db.batch();
        String finalName = null;
        if (!CategorySuggestion.REJECTED.equals(status)) {
            finalName = categoryName;
            String categoryId = null;
            for (ReferenceItem category : categories) {
                if (category.name.equalsIgnoreCase(categoryName)) {
                    categoryId = category.id;
                    finalName = category.name;
                }
            }
            if (categoryId == null) {
                DocumentReference created = db.collection(Collections.CATEGORIES).document();
                Map<String, Object> data = new HashMap<>();
                data.put("name", categoryName);
                batch.set(created, data);
                categoryId = created.getId();
            }
            batch.update(db.collection(Collections.INGREDIENTS).document(s.ingredientId),
                    "categoryId", categoryId);
        }
        batch.update(db.collection(Collections.SUGGESTIONS).document(s.id),
                "status", status, "finalCategoryName", finalName, "adminComment", comment);

        String message = "Predlog „" + s.proposedName + "“ za namirnicu " + s.ingredientName;
        if (CategorySuggestion.ACCEPTED.equals(status)) message += " je prihvaćen.";
        else if (CategorySuggestion.REJECTED.equals(status)) message += " je odbijen.";
        else message += " je izmenjen. Nova kategorija: " + finalName + ".";
        if (!comment.isEmpty()) message += " Komentar: " + comment;
        String text = message;

        batch.commit()
                .addOnSuccessListener(v -> notifications.send(s.userId,
                        AppNotification.CATEGORY_SUGGESTION, "Odluka o predlogu", text, s.id))
                .addOnFailureListener(callback::onError);
    }
}