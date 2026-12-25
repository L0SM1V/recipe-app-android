package rs.ftn.recipeapp.notification;

import android.content.Context;
import android.util.Log;

import com.google.firebase.firestore.ListenerRegistration;

import java.util.List;

import rs.ftn.recipeapp.data.model.AppNotification;
import rs.ftn.recipeapp.data.repository.DataCallback;
import rs.ftn.recipeapp.data.repository.NotificationRepository;

public class NotificationWatcher {
    private final NotificationRepository repository = new NotificationRepository();
    private ListenerRegistration registration;

    public void start(Context context, String userId) {
        stop();
        if (userId == null) return;
        Context app = context.getApplicationContext();
        registration = repository.listen(userId, new DataCallback<List<AppNotification>>() {
            @Override
            public void onSuccess(List<AppNotification> items) {
                for (AppNotification n : items) {
                    if (n.delivered) continue;
                    SystemNotifier.show(app, n.id.hashCode(), n.title, n.message);
                    repository.setDelivered(n.id);
                }
            }

            @Override
            public void onError(Exception e) {
                Log.e("Notifications", "Listen failed", e);
            }
        });
    }

    public void stop() {
        if (registration != null) registration.remove();
        registration = null;
    }
}