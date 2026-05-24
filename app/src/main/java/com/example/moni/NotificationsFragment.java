package com.example.moni;

import android.content.Intent;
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

import java.util.List;

public class NotificationsFragment extends Fragment {

    private NotificationAdapter adapter;
    private RecyclerView recycler;
    private View layoutNotificationsEmpty;
    private final Runnable refreshListener = this::refreshList;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_notifications, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        layoutNotificationsEmpty = view.findViewById(R.id.layoutNotificationsEmpty);
        recycler = view.findViewById(R.id.recyclerNotifications);
        adapter = new NotificationAdapter(notification -> {
            String noteId = notification.getNoteId();
            if (noteId != null && !noteId.isEmpty() && getActivity() != null) {
                Intent intent = new Intent(getActivity(), ExpenseDetailActivity.class);
                intent.putExtra(ExpenseDetailActivity.EXTRA_NOTE_ID, noteId);
                startActivity(intent);
            }
        });
        recycler.setLayoutManager(new LinearLayoutManager(requireContext()));
        recycler.setAdapter(adapter);

        view.findViewById(R.id.btnClearNotifications).setOnClickListener(v -> {
            NotificationStore.INSTANCE.clear();
            refreshList();
            if (getActivity() instanceof HomeActivity) {
                ((HomeActivity) getActivity()).updateNotificationBadge();
            }
        });

        refreshList();
    }

    @Override
    public void onResume() {
        super.onResume();
        NotificationStore.INSTANCE.markAllRead();
        NotificationStore.INSTANCE.addListener(refreshListener);
        refreshList();
        if (getActivity() instanceof HomeActivity) {
            ((HomeActivity) getActivity()).updateNotificationBadge();
        }
    }

    @Override
    public void onPause() {
        NotificationStore.INSTANCE.removeListener(refreshListener);
        super.onPause();
    }

    private void refreshList() {
        if (!isAdded() || getView() == null || adapter == null) {
            return;
        }
        List<AppNotification> list = NotificationStore.INSTANCE.getAll();
        adapter.setItems(list);
        boolean empty = list.isEmpty();
        layoutNotificationsEmpty.setVisibility(empty ? View.VISIBLE : View.GONE);
        recycler.setVisibility(empty ? View.GONE : View.VISIBLE);
    }
}
