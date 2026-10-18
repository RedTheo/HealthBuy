package com.example.healthbuy;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

public class HistoryFragment extends Fragment {

    private RecyclerView recyclerView;
    private HistoryAdapter adapter;
    private TextView titleTv;
    private List<ScanItem> historyItems = new ArrayList<>();
    private boolean isFavoritesOnly = false;

    public static HistoryFragment newInstance(boolean favoritesOnly) {
        HistoryFragment fragment = new HistoryFragment();
        Bundle args = new Bundle();
        args.putBoolean("favorites_only", favoritesOnly);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            isFavoritesOnly = getArguments().getBoolean("favorites_only");
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_history, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        titleTv = view.findViewById(R.id.history_title);
        recyclerView = view.findViewById(R.id.history_recycler_view);
        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        adapter = new HistoryAdapter();
        
        if (getActivity() instanceof HistoryAdapter.OnItemInteractionListener) {
            adapter.setOnItemInteractionListener((HistoryAdapter.OnItemInteractionListener) getActivity());
        }
        
        recyclerView.setAdapter(adapter);
        
        // Update title based on mode
        if (isFavoritesOnly) {
            titleTv.setText("Favorites");
        } else {
            titleTv.setText("Recent Scans");
        }
        
        updateAdapterItems();

        if (getActivity() instanceof MainActivity) {
            ((MainActivity) getActivity()).requestDataRefresh();
        }
    }

    public void updateHistory(List<ScanItem> items) {
        this.historyItems = items;
        if (isAdded()) {
            updateAdapterItems();
        }
    }

    private void updateAdapterItems() {
        if (adapter == null) return;
        adapter.setItems(historyItems, isFavoritesOnly);
    }
    
    public boolean isFavoritesOnly() {
        return isFavoritesOnly;
    }
}
