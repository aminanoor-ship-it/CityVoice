package com.cityvoice.app.adapters;

import android.annotation.SuppressLint;
import android.graphics.Typeface;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.cityvoice.app.databinding.ItemNotificationBinding;
import com.cityvoice.app.models.Notification;
import com.cityvoice.app.utils.DateUtils;

import java.util.ArrayList;
import java.util.List;

/** Shows the locally stored notifications of the logged-in user. */
public class NotificationAdapter extends RecyclerView.Adapter<NotificationAdapter.Holder> {
    public interface OnNotificationClick {
        void onClick(Notification notification);
    }

    private final List<Notification> notifications = new ArrayList<>();
    private final OnNotificationClick listener;

    public NotificationAdapter(OnNotificationClick listener) {
        this.listener = listener;
    }

    @SuppressLint("NotifyDataSetChanged")
    public void setNotifications(List<Notification> newNotifications) {
        notifications.clear();
        notifications.addAll(newNotifications);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Holder(ItemNotificationBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        Notification notification = notifications.get(position);
        holder.views.messageText.setText(notification.getMessage());
        holder.views.messageText.setTypeface(null,
                notification.isRead() ? Typeface.NORMAL : Typeface.BOLD);
        holder.views.timeText.setText(DateUtils.dateTime(notification.getCreatedAt()));
        holder.views.unreadDot.setVisibility(
                notification.isRead() ? View.INVISIBLE : View.VISIBLE);
        holder.itemView.setOnClickListener(v -> listener.onClick(notification));
    }

    @Override
    public int getItemCount() {
        return notifications.size();
    }

    public static class Holder extends RecyclerView.ViewHolder {
        final ItemNotificationBinding views;

        Holder(ItemNotificationBinding views) {
            super(views.getRoot());
            this.views = views;
        }
    }
}
