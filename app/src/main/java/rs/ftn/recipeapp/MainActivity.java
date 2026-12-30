package rs.ftn.recipeapp;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentTransaction;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.firebase.auth.FirebaseAuth;

import rs.ftn.recipeapp.data.seed.DatabaseSeeder;
import rs.ftn.recipeapp.data.seed.MapRecipeSeeder;
import rs.ftn.recipeapp.domain.SessionManager;
import rs.ftn.recipeapp.notification.NotificationWatcher;
import rs.ftn.recipeapp.notification.SystemNotifier;
import rs.ftn.recipeapp.ui.admin.AdminFragment;
import rs.ftn.recipeapp.ui.common.PlaceholderFragment;
import rs.ftn.recipeapp.ui.home.HomeFragment;
import rs.ftn.recipeapp.ui.map.MapFragment;
import rs.ftn.recipeapp.ui.notifications.NotificationsFragment;
import rs.ftn.recipeapp.ui.pantry.PantryFragment;
import rs.ftn.recipeapp.ui.shopping.ShoppingFragment;
import rs.ftn.recipeapp.ui.suggestion.SuggestCategoryFragment;

public class MainActivity extends AppCompatActivity {
    private final NotificationWatcher watcher = new NotificationWatcher();
    private FirebaseAuth.AuthStateListener authListener;
    private final ActivityResultLauncher<String> permissionRequest = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(), granted -> { });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());
        setContentView(R.layout.activity_main);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return WindowInsetsCompat.CONSUMED;
        });

        BottomNavigationView bottomNav = findViewById(R.id.bottom_nav);
        bottomNav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            boolean isPublic = id == R.id.nav_home || id == R.id.nav_map;
            clearBackStack();
            show(screen(String.valueOf(item.getTitle()), isPublic), false);
            return true;
        });

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == R.id.action_admin) {
                clearBackStack();
                show(new AdminFragment(), true);
            } else if (item.getItemId() == R.id.action_suggest) {
                clearBackStack();
                show(new SuggestCategoryFragment(), true);
            } else {
                openNotifications();
            }
            return true;
        });

        authListener = auth -> {
            watcher.start(this, SessionManager.getUserId(this));
            SessionManager.checkAdmin(this, isAdmin ->
                    toolbar.getMenu().findItem(R.id.action_admin).setVisible(isAdmin));
        };
        FirebaseAuth.getInstance().addAuthStateListener(authListener);

        if (savedInstanceState == null) {
            bottomNav.setSelectedItemId(R.id.nav_home);
            handleIntent(getIntent());
        }
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(this,
                Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            permissionRequest.launch(Manifest.permission.POST_NOTIFICATIONS);
        }
        DatabaseSeeder.seedIfNeeded();
        MapRecipeSeeder.seedIfNeeded();
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        handleIntent(intent);
    }

    @Override
    protected void onDestroy() {
        FirebaseAuth.getInstance().removeAuthStateListener(authListener);
        watcher.stop();
        super.onDestroy();
    }

    private void handleIntent(Intent intent) {
        if (intent.getBooleanExtra(SystemNotifier.EXTRA_OPEN_NOTIFICATIONS, false)) {
            openNotifications();
        }
    }

    private void openNotifications() {
        clearBackStack();
        show(new NotificationsFragment(), true);
    }

    // Kolege ovdje zamjenjuju placeholder svojim fragmentima.
    private Fragment screen(String title, boolean isPublic) {
        if (title.equals(getString(R.string.nav_home))) {
            return new HomeFragment();
        }
        if (title.equals(getString(R.string.nav_map))) {
            return new MapFragment();
        }
        if (title.equals(getString(R.string.nav_pantry))) {
            return new PantryFragment();
        }
        if (title.equals(getString(R.string.nav_shopping))) {
            return new ShoppingFragment();
        }
        if (!isPublic && !SessionManager.isLoggedIn()) {
            return PlaceholderFragment.newInstance(getString(R.string.login_required));
        }
        return PlaceholderFragment.newInstance(title);
    }

    private void clearBackStack() {
        getSupportFragmentManager().popBackStack(null, FragmentManager.POP_BACK_STACK_INCLUSIVE);
    }

    private void show(Fragment fragment, boolean addToBackStack) {
        FragmentTransaction transaction = getSupportFragmentManager().beginTransaction()
                .replace(R.id.fragment_container, fragment);
        if (addToBackStack) {
            transaction.addToBackStack(null);
        }
        transaction.commit();
    }
}