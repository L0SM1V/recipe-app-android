package rs.ftn.recipeapp;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentTransaction;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.bottomnavigation.BottomNavigationView;

import rs.ftn.recipeapp.data.seed.DatabaseSeeder;
import rs.ftn.recipeapp.domain.SessionManager;
import rs.ftn.recipeapp.ui.admin.AdminFragment;
import rs.ftn.recipeapp.ui.common.PlaceholderFragment;

public class MainActivity extends AppCompatActivity {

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
            } else {
                show(screen(getString(R.string.notifications), false), true);
            }
            return true;
        });
        SessionManager.checkAdmin(this, isAdmin ->
                toolbar.getMenu().findItem(R.id.action_admin).setVisible(isAdmin));

        if (savedInstanceState == null) {
            bottomNav.setSelectedItemId(R.id.nav_home);
        }
        DatabaseSeeder.seedIfNeeded();
    }


    private Fragment screen(String title, boolean isPublic) {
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