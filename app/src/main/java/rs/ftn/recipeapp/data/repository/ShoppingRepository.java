package rs.ftn.recipeapp.data.repository;

import android.content.Context;

import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.List;

import rs.ftn.recipeapp.data.model.ShoppingList;
import rs.ftn.recipeapp.notification.ShoppingReminderWorker;

public class ShoppingRepository {
    private final Context context;

    public ShoppingRepository(Context context) {
        this.context = context.getApplicationContext();
    }

    public ListenerRegistration listen(String userId, DataCallback<List<ShoppingList>> callback) {
        return lists(userId).addSnapshotListener((snapshot, error) -> {
            if (error != null) callback.onError(error);
            else if (snapshot != null) callback.onSuccess(snapshot.toObjects(ShoppingList.class));
        });
    }

    /** list.id == null znaci nova lista. */
    public void save(String userId, ShoppingList list, DataCallback<Void> callback) {
        DocumentReference ref = list.id == null
                ? lists(userId).document() : lists(userId).document(list.id);
        list.id = ref.getId();
        ref.set(list).addOnFailureListener(callback::onError);
        if (list.archived || list.shoppingAt == null) {
            ShoppingReminderWorker.cancel(context, list.id);
        } else {
            ShoppingReminderWorker.schedule(context, userId, list);
        }
    }

    public void delete(String userId, ShoppingList list, DataCallback<Void> callback) {
        lists(userId).document(list.id).delete().addOnFailureListener(callback::onError);
        ShoppingReminderWorker.cancel(context, list.id);
    }

    private static CollectionReference lists(String userId) {
        return FirebaseFirestore.getInstance().collection(Collections.USERS).document(userId)
                .collection(Collections.SHOPPING_LISTS);
    }
}
