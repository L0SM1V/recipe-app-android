package rs.ftn.recipeapp.ui.admin;

import android.util.Log;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.google.firebase.firestore.ListenerRegistration;

import java.text.Collator;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import rs.ftn.recipeapp.R;
import rs.ftn.recipeapp.data.model.ReferenceItem;
import rs.ftn.recipeapp.data.repository.DataCallback;
import rs.ftn.recipeapp.data.repository.ReferenceRepository;

public class ReferenceViewModel extends ViewModel {
    private final ReferenceRepository repository = new ReferenceRepository();
    private final MutableLiveData<List<ReferenceItem>> items = new MutableLiveData<>(new ArrayList<>());
    private final MutableLiveData<Integer> message = new MutableLiveData<>();
    private ListenerRegistration registration;
    private String collection;

    public LiveData<List<ReferenceItem>> getItems() { return items; }

    public LiveData<Integer> getMessage() { return message; }

    public void messageShown() { message.setValue(null); }

    public void start(String collectionName) {
        if (registration != null) return;
        collection = collectionName;
        registration = repository.listen(collection, new DataCallback<List<ReferenceItem>>() {
            @Override
            public void onSuccess(List<ReferenceItem> data) {
                Collator collator = Collator.getInstance(Locale.forLanguageTag("sr-Latn-RS"));
                data.sort((a, b) -> collator.compare(a.name, b.name));
                items.setValue(data);
            }

            @Override
            public void onError(Exception e) { fail(e); }
        });
    }

    /** item == null znaci dodavanje nove stavke. */
    public void save(ReferenceItem item, String input) {
        String name = input.trim();
        if (name.isEmpty()) {
            message.setValue(R.string.error_name_empty);
            return;
        }
        for (ReferenceItem other : items.getValue()) {
            boolean same = item != null && other.id.equals(item.id);
            if (!same && other.name.equalsIgnoreCase(name)) {
                message.setValue(R.string.error_name_exists);
                return;
            }
        }
        if (item == null) repository.add(collection, name, writeCallback());
        else repository.rename(collection, item.id, name, writeCallback());
    }

    public void delete(ReferenceItem item) {
        repository.deleteIfUnused(collection, item.id, new DataCallback<Boolean>() {
            @Override
            public void onSuccess(Boolean deleted) {
                if (!deleted) message.setValue(R.string.error_in_use);
            }

            @Override
            public void onError(Exception e) { fail(e); }
        });
    }

    private DataCallback<Void> writeCallback() {
        return new DataCallback<Void>() {
            @Override
            public void onSuccess(Void data) { }

            @Override
            public void onError(Exception e) { fail(e); }
        };
    }

    private void fail(Exception e) {
        Log.e("Reference", "Operation failed", e);
        message.setValue(R.string.error_generic);
    }

    @Override
    protected void onCleared() {
        if (registration != null) registration.remove();
    }
}