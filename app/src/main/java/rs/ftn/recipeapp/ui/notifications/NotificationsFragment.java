package rs.ftn.recipeapp.ui.notifications;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.bottomnavigation.BottomNavigationView;

import rs.ftn.recipeapp.R;
import rs.ftn.recipeapp.data.model.AppNotification;
import rs.ftn.recipeapp.domain.SessionManager;
import rs.ftn.recipeapp.ui.shopping.ShoppingListFragment;

public class NotificationsFragment extends Fragment implements NotificationAdapter.Listener {
    private NotificationsViewModel viewModel;

    public NotificationsFragment() {
        super(R.layout.fragment_notifications);
    }

    @Override
    public void onViewCreated(@NonNull View view, Bundle state) {
        TextView empty = view.findViewById(R.id.empty);
        String userId = SessionManager.getUserId(requireContext());
        if (userId == null) {
            empty.setText(R.string.login_required);
            return;
        }
        NotificationAdapter adapter = new NotificationAdapter(this);
        RecyclerView list = view.findViewById(R.id.list);
        list.setLayoutManager(new LinearLayoutManager(requireContext()));
        list.setAdapter(adapter);

        viewModel = new ViewModelProvider(this).get(NotificationsViewModel.class);
        viewModel.start(userId);
        viewModel.getItems().observe(getViewLifecycleOwner(), items -> {
            adapter.setItems(items);
            empty.setVisibility(items.isEmpty() ? View.VISIBLE : View.GONE);
        });
    }

    @Override
    public void onOpen(AppNotification n) {
        viewModel.setRead(n, true);
        // Ovdje se kasnije otvara ciljni ekran prema n.type i n.targetId.
        BottomNavigationView nav = requireActivity().findViewById(R.id.bottom_nav);
        if (AppNotification.INGREDIENT_EXPIRY.equals(n.type)) {
            nav.setSelectedItemId(R.id.nav_pantry);
        } else if (AppNotification.SHOPPING_REMINDER.equals(n.type)) {
            FragmentManager manager = getParentFragmentManager();
            nav.setSelectedItemId(R.id.nav_shopping);
            manager.beginTransaction()
                    .replace(R.id.fragment_container, ShoppingListFragment.newInstance(n.targetId))
                    .addToBackStack(null)
                    .commit();
        }
    }

    @Override
    public void onToggle(AppNotification n) {
        viewModel.setRead(n, !n.read);
    }
}