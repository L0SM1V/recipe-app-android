package rs.ftn.recipeapp.domain;

import android.content.Context;
import android.content.pm.ApplicationInfo;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.function.Consumer;

import rs.ftn.recipeapp.data.repository.Collections;

public final class SessionManager {
    // PRIVREMENO: postaviti na false kada student 1 zavrsi prijavu.
    private static final boolean DEV_ADMIN = true;
    private static final String DEV_USER_ID = "dev-user";

    private SessionManager() {}

    public static boolean isLoggedIn() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        return user != null && user.isEmailVerified();
    }

    /** Vraca null za gosta. */
    public static String getUserId(Context context) {
        if (isLoggedIn()) return FirebaseAuth.getInstance().getCurrentUser().getUid();
        return isDevMode(context) ? DEV_USER_ID : null;
    }

    public static void checkAdmin(Context context, Consumer<Boolean> result) {
        if (isDevMode(context)) {
            result.accept(true);
            return;
        }
        if (!isLoggedIn()) {
            result.accept(false);
            return;
        }
        FirebaseFirestore.getInstance().collection(Collections.USERS)
                .document(FirebaseAuth.getInstance().getCurrentUser().getUid()).get()
                .addOnSuccessListener(doc -> result.accept("ADMIN".equals(doc.getString("role"))))
                .addOnFailureListener(e -> result.accept(false));
    }

    private static boolean isDevMode(Context context) {
        return DEV_ADMIN
                && (context.getApplicationInfo().flags & ApplicationInfo.FLAG_DEBUGGABLE) != 0;
    }

    public static void checkAdmin(Context context, Consumer<Boolean> result) {
        boolean debug = (context.getApplicationInfo().flags & ApplicationInfo.FLAG_DEBUGGABLE) != 0;
        if (debug && DEV_ADMIN) {
            result.accept(true);
            return;
        }
        if (!isLoggedIn()) {
            result.accept(false);
            return;
        }
        String uid = FirebaseAuth.getInstance().getCurrentUser().getUid();
        FirebaseFirestore.getInstance().collection(Collections.USERS).document(uid).get()
                .addOnSuccessListener(doc -> result.accept("ADMIN".equals(doc.getString("role"))))
                .addOnFailureListener(e -> result.accept(false));
    }
}