package rs.ftn.recipeapp.data.repository;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.util.LruCache;

import com.google.firebase.firestore.Blob;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.Collections;

public class ImageRepository {
    private static final LruCache<String, Bitmap> CACHE = new LruCache<>(30);
    private final FirebaseFirestore db = FirebaseFirestore.getInstance();

    /** jpeg mora biti prethodno smanjen na oko 200 KB. Vraca ID slike. */
    public String save(byte[] jpeg) {
        DocumentReference ref = db.collection("images").document();
        ref.set(Collections.singletonMap("data", Blob.fromBytes(jpeg)));
        return ref.getId();
    }

    public void load(String id, DataCallback<Bitmap> callback) {
        Bitmap cached = CACHE.get(id);
        if (cached != null) {
            callback.onSuccess(cached);
            return;
        }
        db.collection("images").document(id).get()
                .addOnSuccessListener(doc -> {
                    Blob blob = doc.getBlob("data");
                    if (blob == null) return;
                    byte[] bytes = blob.toBytes();
                    Bitmap bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
                    if (bitmap == null) return;
                    CACHE.put(id, bitmap);
                    callback.onSuccess(bitmap);
                })
                .addOnFailureListener(callback::onError);
    }
}