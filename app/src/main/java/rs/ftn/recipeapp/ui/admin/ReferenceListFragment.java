package rs.ftn.recipeapp.ui.admin;

import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import rs.ftn.recipeapp.R;
import rs.ftn.recipeapp.data.model.ReferenceItem;

public class ReferenceListFragment extends Fragment implements ReferenceAdapter.Listener {
    private static final String ARG_COLLECTION = "collection";
    private static final String ARG_TITLE = "title";

    private ReferenceViewModel viewModel;

    public ReferenceListFragment() {
        super(R.layout.fragment_reference_list);
    }

    public static ReferenceListFragment newInstance(String collection, String title) {
        ReferenceListFragment fragment = new ReferenceListFragment();
        Bundle args = new Bundle();
        args.putString(ARG_COLLECTION, collection);
        args.putString(ARG_TITLE, title);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onViewCreated(@NonNull View view, Bundle state) {
        TextView title = view.findViewById(R.id.title);
        title.setText(requireArguments().getString(ARG_TITLE));

        ReferenceAdapter adapter = new ReferenceAdapter(this);
        RecyclerView list = view.findViewById(R.id.list);
        list.setLayoutManager(new LinearLayoutManager(requireContext()));
        list.setAdapter(adapter);
        view.findViewById(R.id.add).setOnClickListener(v -> showForm(null));

        viewModel = new ViewModelProvider(this).get(ReferenceViewModel.class);
        viewModel.start(requireArguments().getString(ARG_COLLECTION));
        viewModel.getItems().observe(getViewLifecycleOwner(), adapter::setItems);
        viewModel.getMessage().observe(getViewLifecycleOwner(), message -> {
            if (message == null) return;
            Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show();
            viewModel.messageShown();
        });
    }

    @Override
    public void onEdit(ReferenceItem item) {
        showForm(item);
    }

    @Override
    public void onDelete(ReferenceItem item) {
        new MaterialAlertDialogBuilder(requireContext())
                .setMessage(getString(R.string.delete_confirm, item.name))
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.delete, (d, w) -> viewModel.delete(item))
                .show();
    }

    private void showForm(@Nullable ReferenceItem item) {
        EditText input = new EditText(requireContext());
        input.setHint(R.string.name_hint);
        input.setSingleLine(true);
        if (item != null) input.setText(item.name);
        FrameLayout box = new FrameLayout(requireContext());
        int padding = (int) (24 * getResources().getDisplayMetrics().density);
        box.setPadding(padding, 0, padding, 0);
        box.addView(input);

        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(item == null ? R.string.add : R.string.edit)
                .setView(box)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.save,
                        (d, w) -> viewModel.save(item, input.getText().toString()))
                .show();
    }
}