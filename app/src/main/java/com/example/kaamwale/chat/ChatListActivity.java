package com.example.kaamwale.chat;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.kaamwale.R;
import com.example.kaamwale.adapters.ConversationAdapter;
import com.example.kaamwale.models.ChatRoom;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

public class ChatListActivity extends AppCompatActivity implements ConversationAdapter.OnConversationClickListener {

    private static final String TAG = "ChatListActivity";

    private RecyclerView chatListRecyclerView;
    private ConversationAdapter adapter;
    private List<ChatRoom> chatRooms;

    private FirebaseAuth mAuth;
    private DatabaseReference chatsRootRef; // Reference to /chats node

    private ValueEventListener chatRoomsListener; // To manage listener lifecycle

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_chat_list);

        mAuth = FirebaseAuth.getInstance();
        // Explicitly specify the Realtime Database URL here, as your DB is regional
        chatsRootRef = FirebaseDatabase.getInstance("https://kaamwale-9e209-default-rtdb.asia-southeast1.firebasedatabase.app/").getReference().child("chats");
        Log.d(TAG, "Firebase Realtime DB chatsRootRef path: " + chatsRootRef.getPath());

        chatListRecyclerView = findViewById(R.id.chatListRecyclerView);
        chatListRecyclerView.setLayoutManager(new LinearLayoutManager(this));

        chatRooms = new ArrayList<>();
        // The adapter needs the current user's UID, so ensure mAuth.getCurrentUser() is not null here
        FirebaseUser currentUser = mAuth.getCurrentUser();
        if (currentUser == null) {
            Log.e(TAG, "onCreate: Current user is null, finishing activity.");
            Toast.makeText(this, "You must be logged in to view chats.", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }
        String currentUserId = currentUser.getUid();
        Log.d(TAG, "onCreate: Current logged-in user UID: " + currentUserId);

        adapter = new ConversationAdapter(chatRooms, currentUserId, this);
        chatListRecyclerView.setAdapter(adapter);

        loadChatRooms();
    }

    private void loadChatRooms() {
        FirebaseUser currentUser = mAuth.getCurrentUser();
        if (currentUser == null) {
            Log.e(TAG, "loadChatRooms: Current user is null, finishing activity.");
            Toast.makeText(this, "You must be logged in to view chats.", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        String currentUserId = currentUser.getUid();
        Log.d(TAG, "loadChatRooms: Loading chat rooms for user UID: " + currentUserId);

        if (chatRoomsListener != null) {
            chatsRootRef.removeEventListener(chatRoomsListener);
            Log.d(TAG, "Removed previous chatRoomsListener.");
        }

        chatRoomsListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                Log.d(TAG, "chatRoomsListener.onDataChange triggered. Total children at /chats: " + snapshot.getChildrenCount());
                chatRooms.clear();
                for (DataSnapshot chatSnapshot : snapshot.getChildren()) {
                    String chatId = chatSnapshot.getKey();
                    Log.d(TAG, "Processing chat room with ID: " + chatId);
                    if (chatId == null) {
                        Log.w(TAG, "Skipping chatSnapshot with null key.");
                        continue;
                    }

                    // Check if current user is a participant in this chat room
                    DataSnapshot participantsSnapshot = chatSnapshot.child("participants");
                    boolean isParticipant = participantsSnapshot.child(currentUserId).exists();

                    Log.d(TAG, "Chat ID " + chatId + ": current user UID (" + currentUserId + ") is participant? " + isParticipant);

                    if (isParticipant) {
                        String lastMessageText = chatSnapshot.child("lastMessage").getValue(String.class);
                        Long lastMessageTimestamp = chatSnapshot.child("lastMessageTimestamp").getValue(Long.class);

                        // Extract participants list from the snapshot
                        List<String> participants = new ArrayList<>();
                        for (DataSnapshot participantIdSnapshot : participantsSnapshot.getChildren()) {
                            participants.add(participantIdSnapshot.getKey());
                        }
                        Log.d(TAG, "Chat ID " + chatId + ": participants found: " + participants);

                        ChatRoom chatRoom = new ChatRoom(
                                chatId,
                                participants,
                                lastMessageText != null ? lastMessageText : "",
                                lastMessageTimestamp != null ? lastMessageTimestamp : 0L
                        );
                        chatRooms.add(chatRoom);
                        Log.d(TAG, "Added chat room to list: " + chatRoom.getChatId());
                    } else {
                        Log.d(TAG, "Current user UID " + currentUserId + " is NOT a participant in chat ID: " + chatId + ". Skipping.");
                    }
                }
                // Sort chat rooms by last message timestamp (most recent first)
                Collections.sort(chatRooms, (c1, c2) -> Long.compare(c2.getLastMessageTimestamp(), c1.getLastMessageTimestamp()));
                adapter.notifyDataSetChanged();
                Log.d(TAG, "Updated chat list with " + chatRooms.size() + " conversations.");
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Log.e(TAG, "chatRoomsListener.onCancelled triggered for /chats: " + error.getMessage() + ", Code: " + error.getCode());
                Toast.makeText(ChatListActivity.this, "Failed to load chats: " + error.getMessage(), Toast.LENGTH_SHORT).show();
            }
        };
        chatsRootRef.addValueEventListener(chatRoomsListener);
        Log.d(TAG, "Attached Realtime Database chat rooms listener to: " + chatsRootRef.getPath());
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (chatRoomsListener != null) {
            chatsRootRef.removeEventListener(chatRoomsListener);
            Log.d(TAG, "Removed chat rooms listener in onPause.");
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadChatRooms(); // Reload and re-attach listener
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (chatRoomsListener != null) {
            chatsRootRef.removeEventListener(chatRoomsListener);
            Log.d(TAG, "Removed chat rooms listener in onDestroy.");
        }
    }

    @Override
    public void onConversationClick(ChatRoom chatRoom, String chatPartnerId, String chatPartnerName) {
        Log.d(TAG, "Conversation clicked with partner: " + chatPartnerName + " (ID: " + chatPartnerId + ")");
        Intent intent = new Intent(ChatListActivity.this, ChatActivity.class);
        intent.putExtra("otherUserId", chatPartnerId);
        intent.putExtra("otherUserName", chatPartnerName);
        startActivity(intent);
    }
}
