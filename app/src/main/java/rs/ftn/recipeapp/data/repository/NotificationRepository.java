package rs.ftn.recipeapp.data.repository;

import android.util.Log;

import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.List;

import rs.ftn.recipeapp.data.model.AppNotification;

public class NotificationRepository {
    private static final String TAG = "Notifications";
    private final FirebaseFirestore db = FirebaseFirestore.getInstance();

    public void send(String userId, String type, String title, String message, String targetId) {
        AppNotification notification = new AppNotification();
        notification.userId = userId;
        notification.type = type;
        notification.title = title;
        notification.message = message;
        notification.targetId = targetId;
        db.collection(Collections.NOTIFICATIONS).add(notification)
                .addOnFailureListener(e -> Log.e(TAG, "Send failed", e));
    }

    /** Samo upisuje zapis, za notifikaciju koja je vec prikazana preko SystemNotifier. */
    public void saveDelivered(String userId, String type, String title, String message,
                              String targetId) {
        AppNotification notification = new AppNotification();
        notification.userId = userId;
        notification.type = type;
        notification.title = title;
        notification.message = message;
        notification.targetId = targetId;
        notification.delivered = true;
        db.collection(Collections.NOTIFICATIONS).add(notification)
                .addOnFailureListener(e -> Log.e(TAG, "Save failed", e));
    }

    public void sendToAdmins(String type, String title, String message, String targetId) {
        db.collection(Collections.USERS).whereEqualTo("role", "ADMIN").get()
                .addOnSuccessListener(admins -> {
                    for (QueryDocumentSnapshot admin : admins) {
                        send(admin.getId(), type, title, message, targetId);
                    }
                })
                .addOnFailureListener(e -> Log.e(TAG, "Send to admins failed", e));
    }

    public ListenerRegistration listen(String userId, DataCallback<List<AppNotification>> callback) {
        return db.collection(Collections.NOTIFICATIONS).whereEqualTo("userId", userId)
                .addSnapshotListener((snapshot, error) -> {
                    if (error != null) {
                        callback.onError(error);
                        return;
                    }
                    if (snapshot == null) return;
                    List<AppNotification> items = snapshot.toObjects(AppNotification.class,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE);
                    items.sort((a, b) -> time(b) < time(a) ? -1 : time(b) > time(a) ? 1 : 0);
                    callback.onSuccess(items);
                });
    }

    public void setRead(String id, boolean read) {
        db.collection(Collections.NOTIFICATIONS).document(id).update("read", read);
    }

    public void setDelivered(String id) {
        db.collection(Collections.NOTIFICATIONS).document(id).update("delivered", true);
    }

    private static long time(AppNotification n) {
        return n.createdAt == null ? 0 : n.createdAt.getTime();
    }
}