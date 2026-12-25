package rs.ftn.recipeapp.ui.notifications;

import android.util.Log;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.google.firebase.firestore.ListenerRegistration;

import java.util.List;

import rs.ftn.recipeapp.data.model.AppNotification;
import rs.ftn.recipeapp.data.repository.DataCallback;
import rs.ftn.recipeapp.data.repository.NotificationRepository;

public class NotificationsViewModel extends ViewModel {
    private final NotificationRepository repository = new NotificationRepository();
    private final MutableLiveData<List<AppNotification>> items = new MutableLiveData<>();
    private ListenerRegistration registration;

    public LiveData<List<AppNotification>> getItems() { return items; }

    public void start(String userId) {
        if (registration != null) return;
        registration = repository.listen(userId, new DataCallback<List<AppNotification>>() {
            @Override
            public void onSuccess(List<AppNotification> data) { items.setValue(data); }

            @Override
            public void onError(Exception e) { Log.e("Notifications", "Load failed", e); }
        });
    }

    public void setRead(AppNotification n, boolean read) {
        repository.setRead(n.id, read);
    }

    @Override
    protected void onCleared() {
        if (registration != null) registration.remove();
    }
}