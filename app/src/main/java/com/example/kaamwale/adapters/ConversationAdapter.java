package com.example.kaamwale.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.kaamwale.R;
import com.example.kaamwale.models.ChatRoom;
import com.example.kaamwale.models.User;
import com.google.firebase.firestore.FirebaseFirestore;

import java.text.SimpleDateFormat;
import java.util.List;
import java.util.Locale;

import de.hdodenhof.circleimageview.CircleImageView;

public class ConversationAdapter extends RecyclerView.Adapter<ConversationAdapter.ConversationViewHolder> {

    public interface OnConversationClickListener {
        void onConversationClick(ChatRoom chatRoom, String chatPartnerId, String chatPartnerName);
    }

    private List<ChatRoom> chatRooms;
    private String currentUserId;
    private OnConversationClickListener listener;
    private FirebaseFirestore db;

    public ConversationAdapter(List<ChatRoom> chatRooms, String currentUserId, OnConversationClickListener listener) {
        this.chatRooms = chatRooms;
        this.currentUserId = currentUserId;
        this.listener = listener;
        this.db = FirebaseFirestore.getInstance();
    }

    @NonNull
    @Override
    public ConversationViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.list_item_conversation, parent, false);
        return new ConversationViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ConversationViewHolder holder, int position) {
        ChatRoom chatRoom = chatRooms.get(position);

        // Determine chat partner's UID
        String chatPartnerId = null;
        if (chatRoom.getParticipants() != null) {
            for (String participantId : chatRoom.getParticipants()) {
                if (!participantId.equals(currentUserId)) {
                    chatPartnerId = participantId;
                    break;
                }
            }
        }

        if (chatPartnerId != null) {
            String finalChatPartnerId = chatPartnerId;
            db.collection("users").document(chatPartnerId).get()
                    .addOnSuccessListener(documentSnapshot -> {
                        if (documentSnapshot.exists()) {
                            User partnerUser = documentSnapshot.toObject(User.class);
                            if (partnerUser != null) {
                                holder.tvChatPartnerName.setText(partnerUser.getName());
                                holder.itemView.setOnClickListener(v -> {
                                    if (listener != null) {
                                        listener.onConversationClick(chatRoom, finalChatPartnerId, partnerUser.getName());
                                    }
                                });
                            } else {
                                holder.tvChatPartnerName.setText("Unknown User");
                            }
                        } else {
                            holder.tvChatPartnerName.setText("Unknown User");
                        }
                    })
                    .addOnFailureListener(e -> {
                        holder.tvChatPartnerName.setText("Error User");
                        e.printStackTrace();
                    });
        } else {
            holder.tvChatPartnerName.setText("Invalid Chat");
        }

        holder.tvLastMessage.setText(chatRoom.getLastMessage() != null && !chatRoom.getLastMessage().isEmpty()
                ? chatRoom.getLastMessage()
                : "No messages yet");

        if (chatRoom.getLastMessageTimestamp() > 0) {
            SimpleDateFormat sdf = new SimpleDateFormat("hh:mm a", Locale.getDefault());
            holder.tvLastMessageTime.setText(sdf.format(chatRoom.getLastMessageTimestamp()));
        } else {
            holder.tvLastMessageTime.setText("");
        }

        // Optional: Handle unread count and online indicator if views exist
        if (holder.tvUnreadCount != null) {
            holder.tvUnreadCount.setVisibility(View.GONE);
        }
        if (holder.onlineIndicator != null) {
            holder.onlineIndicator.setVisibility(View.GONE);
        }
    }

    @Override
    public int getItemCount() {
        return chatRooms.size();
    }

    static class ConversationViewHolder extends RecyclerView.ViewHolder {
        CircleImageView profileImageChatList;
        TextView tvChatPartnerName, tvLastMessage, tvLastMessageTime, tvUnreadCount;
        View onlineIndicator;

        public ConversationViewHolder(@NonNull View itemView) {
            super(itemView);
            profileImageChatList = itemView.findViewById(R.id.profile_image_chat_list);
            tvChatPartnerName = itemView.findViewById(R.id.tvChatPartnerName);
            tvLastMessage = itemView.findViewById(R.id.tvLastMessage);
            tvLastMessageTime = itemView.findViewById(R.id.tvLastMessageTime);
            // Optional views - will be null if not in layout
            tvUnreadCount = itemView.findViewById(R.id.tvUnreadCount);
            onlineIndicator = itemView.findViewById(R.id.onlineIndicator);
        }
    }
}