package com.example.kaamwale.adapters;

import android.graphics.Typeface;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.cardview.widget.CardView;
import androidx.recyclerview.widget.RecyclerView;

import com.example.kaamwale.R;
import com.example.kaamwale.models.Notification;
import com.firebase.ui.firestore.FirestoreRecyclerAdapter;
import com.firebase.ui.firestore.FirestoreRecyclerOptions;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

public class NotificationAdapter extends FirestoreRecyclerAdapter<Notification, NotificationAdapter.NotificationViewHolder> {

    public interface OnNotificationClickListener {
        void onNotificationClick(Notification notification);
    }

    private OnNotificationClickListener listener;

    public NotificationAdapter(@NonNull FirestoreRecyclerOptions<Notification> options, OnNotificationClickListener listener) {
        super(options);
        this.listener = listener;
    }

    @Override
    protected void onBindViewHolder(@NonNull NotificationViewHolder holder, int position, @NonNull Notification model) {
        // Set message and time
        holder.tvNotificationMessage.setText(model.getMessage());
        holder.tvNotificationTime.setText(getRelativeTime(model.getTimestamp()));

        // Set icon based on notification type
        int iconRes = getIconForType(model.getType());
        if (holder.ivNotificationIcon != null) {
            holder.ivNotificationIcon.setImageResource(iconRes);
        }

        // Style based on read status
        if (model.isRead()) {
            // Read notification - normal style
            holder.tvNotificationMessage.setTypeface(null, Typeface.NORMAL);
            holder.tvNotificationMessage.setTextColor(0xFF666666); // Gray text
            holder.tvNotificationTime.setTextColor(0xFF999999);

            // Hide unread indicator
            if (holder.unreadIndicator != null) {
                holder.unreadIndicator.setVisibility(View.GONE);
            }

            // Slightly transparent background for read notifications
            if (holder.cardView != null) {
                holder.cardView.setCardBackgroundColor(0xFFF5F5F5); // Light gray background
            }
        } else {
            // Unread notification - bold style
            holder.tvNotificationMessage.setTypeface(null, Typeface.BOLD);
            holder.tvNotificationMessage.setTextColor(0xFF1A1A2E); // Dark text
            holder.tvNotificationTime.setTextColor(0xFF666666);

            // Show unread indicator
            if (holder.unreadIndicator != null) {
                holder.unreadIndicator.setVisibility(View.VISIBLE);
            }

            // White background for unread notifications
            if (holder.cardView != null) {
                holder.cardView.setCardBackgroundColor(0xFFFFFFFF); // White background
            }
        }

        // Handle click
        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onNotificationClick(model);
            }
        });
    }

    @NonNull
    @Override
    public NotificationViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.list_item_notification, parent, false);
        return new NotificationViewHolder(view);
    }

    private int getIconForType(String type) {
        if (type == null) {
            return android.R.drawable.ic_popup_reminder;
        }

        switch (type) {
            case "new_booking_request":
                return android.R.drawable.ic_menu_agenda;
            case "booking_status_update":
                return android.R.drawable.ic_menu_info_details;
            case "new_chat_message":
                return android.R.drawable.ic_menu_send;
            default:
                return android.R.drawable.ic_popup_reminder;
        }
    }

    private String getRelativeTime(long timestamp) {
        long now = System.currentTimeMillis();
        long diff = now - timestamp;

        if (diff < 0) {
            return "Just now"; // Handle future timestamps
        }

        if (diff < TimeUnit.MINUTES.toMillis(1)) {
            return "Just now";
        } else if (diff < TimeUnit.HOURS.toMillis(1)) {
            long minutes = TimeUnit.MILLISECONDS.toMinutes(diff);
            return minutes + " min" + (minutes > 1 ? "s" : "") + " ago";
        } else if (diff < TimeUnit.DAYS.toMillis(1)) {
            long hours = TimeUnit.MILLISECONDS.toHours(diff);
            return hours + " hr" + (hours > 1 ? "s" : "") + " ago";
        } else if (diff < TimeUnit.DAYS.toMillis(7)) {
            long days = TimeUnit.MILLISECONDS.toDays(diff);
            return days + " day" + (days > 1 ? "s" : "") + " ago";
        } else if (diff < TimeUnit.DAYS.toMillis(30)) {
            long weeks = TimeUnit.MILLISECONDS.toDays(diff) / 7;
            return weeks + " week" + (weeks > 1 ? "s" : "") + " ago";
        } else {
            SimpleDateFormat sdf = new SimpleDateFormat("MMM d, yyyy", Locale.getDefault());
            return sdf.format(new Date(timestamp));
        }
    }

    public static class NotificationViewHolder extends RecyclerView.ViewHolder {
        CardView cardView;
        LinearLayout notificationItemLayout;
        ImageView ivNotificationIcon;
        TextView tvNotificationMessage, tvNotificationTime;
        View unreadIndicator;

        public NotificationViewHolder(@NonNull View itemView) {
            super(itemView);
            cardView = (CardView) itemView; // The root view is CardView
            notificationItemLayout = itemView.findViewById(R.id.notification_item_layout);
            tvNotificationMessage = itemView.findViewById(R.id.tvNotificationMessage);
            tvNotificationTime = itemView.findViewById(R.id.tvNotificationTime);
            // Optional views
            ivNotificationIcon = itemView.findViewById(R.id.ivNotificationIcon);
            unreadIndicator = itemView.findViewById(R.id.unreadIndicator);
        }
    }
}