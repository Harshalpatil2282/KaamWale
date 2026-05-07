package com.example.kaamwale.chat;

import android.annotation.SuppressLint;
import android.os.Bundle;
import android.util.Log;
import android.view.MenuItem;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.kaamwale.BuildConfig;
import com.example.kaamwale.R;
import com.example.kaamwale.adapters.MessageAdapter;
import com.example.kaamwale.models.Message;
import com.example.kaamwale.models.User;
import com.example.kaamwale.utils.NotificationHelper;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.google.firebase.firestore.FirebaseFirestore;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
public class ChatActivity extends AppCompatActivity {
    private static final String TAG = "ChatActivity";

    private Toolbar chatToolbar;
    private RecyclerView chatRecyclerView;
    private EditText etMessage;
    private ImageButton btnSendMessage;

    private FirebaseAuth mAuth;
    private FirebaseFirestore firestoreDb; // For fetching user names
    private DatabaseReference chatDbRef; // For Realtime Database chat messages
    private DatabaseReference chatRoomRef; // Reference to the parent chat room

    String apiKey = BuildConfig.GEMINI_API_KEY;

    private String currentUserId;
    private String otherUserId;
    private String chatId;
    private String currentUserName; // Name of the current user
    private String otherUserName; // Name of the chat partner

    private MessageAdapter messageAdapter;
    private List<Message> messages;

    private ValueEventListener messagesValueEventListener; // To manage listener lifecycle
    private ValueEventListener chatRoomExistenceListener; // For initial chat room check

    @SuppressLint("RestrictedApi")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_chat);

        // --- Initialize Firebase ---
        mAuth = FirebaseAuth.getInstance();
        firestoreDb = FirebaseFirestore.getInstance(); // Still use Firestore for user profiles

        FirebaseUser currentUser = mAuth.getCurrentUser();
        if (currentUser == null) {
            Toast.makeText(this, "You must be logged in to chat.", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }
        currentUserId = currentUser.getUid();
        Log.d(TAG, "Current User ID: " + currentUserId);

        // --- Get Intent Data ---
        otherUserId = getIntent().getStringExtra("otherUserId");
        otherUserName = getIntent().getStringExtra("otherUserName"); // Optional, can be fetched if null

        if (otherUserId == null || otherUserId.isEmpty()) {
            Toast.makeText(this, "Chat partner ID missing.", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }
        Log.d(TAG, "Other User ID: " + otherUserId + ", Other User Name: " + otherUserName);

        // --- Generate Chat ID and Realtime DB Refs ---
        chatId = generateChatId(currentUserId, otherUserId);
        // Explicitly specify the Realtime Database URL here
        FirebaseDatabase firebaseDatabase = FirebaseDatabase.getInstance("https://kaamwale-9e209-default-rtdb.asia-southeast1.firebasedatabase.app/");
        chatRoomRef = firebaseDatabase.getReference().child("chats").child(chatId);
        chatDbRef = chatRoomRef.child("messages"); // Messages will be a child of the chat room
        Log.d(TAG, "Generated Chat ID: " + chatId);
        Log.d(TAG, "Chat Room Ref Path: " + chatRoomRef.getPath());
        Log.d(TAG, "Chat Messages Ref Path: " + chatDbRef.getPath());

        // --- UI Initialization ---
        chatToolbar = findViewById(R.id.chatToolbar);
        setSupportActionBar(chatToolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle(otherUserName != null ? otherUserName : "Chat");
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        chatRecyclerView = findViewById(R.id.chatRecyclerView);
        etMessage = findViewById(R.id.etMessage);
        btnSendMessage = findViewById(R.id.btnSendMessage);

        if (btnSendMessage == null) {
            Log.e(TAG, "btnSendMessage is NULL after findViewById!");
            Toast.makeText(this, "Error: Send button not found!", Toast.LENGTH_LONG).show();
        } else {
            Log.d(TAG, "btnSendMessage found: " + (btnSendMessage != null));
        }

        messages = new ArrayList<>();
        messageAdapter = new MessageAdapter(messages, currentUserId);
        LinearLayoutManager layoutManager = new LinearLayoutManager(this);
        layoutManager.setStackFromEnd(true); // New messages appear at the bottom
        chatRecyclerView.setLayoutManager(layoutManager);
        chatRecyclerView.setAdapter(messageAdapter);

        // --- Fetch Current User's Name & Initialize Chat Room ---
        fetchCurrentUserNameAndInitializeChat();

        // --- Send Message Button Listener ---
        btnSendMessage.setOnClickListener(v -> {
            Log.d(TAG, "Send button clicked.");
            sendMessage();
        });
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            finish(); // Go back to the previous activity
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void fetchCurrentUserNameAndInitializeChat() {
        Log.d(TAG, "Fetching current user name...");
        firestoreDb.collection("users").document(currentUserId).get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {
                        User user = documentSnapshot.toObject(User.class);
                        if (user != null && user.getName() != null && !user.getName().isEmpty()) {
                            currentUserName = user.getName();
                        } else {
                            currentUserName = "You"; // Fallback
                        }
                    } else {
                        currentUserName = "You"; // Fallback if user doc not found
                    }
                    Log.d(TAG, "Current User Name fetched: " + currentUserName);
                    initializeChatRoom(); // Initialize chat room after getting current user's name
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error fetching current user name: ", e);
                    currentUserName = "You"; // Fallback on error
                    initializeChatRoom(); // Still try to initialize chat room
                });
    }

    @SuppressLint("RestrictedApi")
    private void initializeChatRoom() {
        Log.d(TAG, "initializeChatRoom() called. Attaching chatRoomExistenceListener.");
        chatRoomExistenceListener = new ValueEventListener() {
            @SuppressLint("RestrictedApi")
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                Log.d(TAG, "chatRoomExistenceListener.onDataChange() triggered. Snapshot exists: " + snapshot.exists());
                if (!snapshot.exists()) {
                    Log.d(TAG, "Chat room does not exist at " + chatRoomRef.getPath() + ", creating it.");
                    Map<String, Boolean> participantsMap = new HashMap<>();
                    participantsMap.put(currentUserId, true);
                    participantsMap.put(otherUserId, true);
                    chatRoomRef.child("participants").setValue(participantsMap)
                            .addOnSuccessListener(aVoid -> {
                                Log.d(TAG, "Chat room created with participants at " + chatRoomRef.getPath() + ": " + participantsMap);
                                listenForMessages(); // Start listening after creation
                            })
                            .addOnFailureListener(e -> {
                                Log.e(TAG, "Error creating chat room at " + chatRoomRef.getPath() + ": ", e);
                                Toast.makeText(ChatActivity.this, "Failed to create chat room.", Toast.LENGTH_SHORT).show();
                                finish();
                            });
                } else {
                    Log.d(TAG, "Chat room already exists at " + chatRoomRef.getPath() + ".");
                    // Check if participants node exists and contains current user
                    if (!snapshot.child("participants").child(currentUserId).exists()) {
                        Log.e(TAG, "Current user (" + currentUserId + ") not found in participants of existing chat room at " + chatRoomRef.getPath() + "!");
                        Toast.makeText(ChatActivity.this, "Access denied to chat room.", Toast.LENGTH_LONG).show();
                        finish();
                        return;
                    }
                    listenForMessages(); // Room exists, just start listening
                }
                // Remove this listener once the initial check is done
                chatRoomRef.removeEventListener(this);
                Log.d(TAG, "Removed chatRoomExistenceListener.");
            }

            @SuppressLint("RestrictedApi")
            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Log.e(TAG, "chatRoomExistenceListener.onCancelled() triggered for " + chatRoomRef.getPath() + ": " + error.getMessage());
                Toast.makeText(ChatActivity.this, "Failed to initialize chat (access denied/error).", Toast.LENGTH_SHORT).show();
                finish();
            }
        };
        chatRoomRef.addListenerForSingleValueEvent(chatRoomExistenceListener);
        Log.d(TAG, "chatRoomExistenceListener attached to " + chatRoomRef.getPath());
    }

    private String generateChatId(String userId1, String userId2) {
        if (userId1.compareTo(userId2) < 0) {
            return userId1 + "_" + userId2;
        } else {
            return userId2 + "_" + userId1;
        }
    }

    private void listenForMessages() {
        Log.d(TAG, "listenForMessages() called. Attaching listener to: " + chatDbRef.getPath());
        if (messagesValueEventListener != null) {
            chatDbRef.removeEventListener(messagesValueEventListener);
            Log.d(TAG, "Removed existing Realtime Database message listener.");
        }

        messagesValueEventListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                Log.d(TAG, "listenForMessages().onDataChange() triggered. Snapshot children count: " + snapshot.getChildrenCount());
                messages.clear();
                for (DataSnapshot postSnapshot : snapshot.getChildren()) {
                    Message message = postSnapshot.getValue(Message.class);
                    if (message != null) {
                        messages.add(message);
                    }
                }
                messageAdapter.notifyDataSetChanged();
                if (!messages.isEmpty()) {
                    chatRecyclerView.scrollToPosition(messages.size() - 1);
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Log.e(TAG, "listenForMessages().onCancelled() triggered: " + error.getMessage());
                Toast.makeText(ChatActivity.this, "Failed to load messages from Realtime DB.", Toast.LENGTH_SHORT).show();
            }
        };
        chatDbRef.orderByChild("timestamp").addValueEventListener(messagesValueEventListener);
        Log.d(TAG, "Attached Realtime Database message listener to " + chatDbRef.getPath());
    }

    private void sendMessage() {
        String messageText = etMessage.getText().toString().trim();

        if (messageText.isEmpty()) {
            Toast.makeText(this, "Message cannot be empty", Toast.LENGTH_SHORT).show();
            return;
        }

        if (currentUserId == null || otherUserId == null || currentUserName == null || chatId == null) {
            Toast.makeText(this, "Chat not fully initialized. Try again.", Toast.LENGTH_SHORT).show();
            return;
        }

        // ✅ 1. Send user message (UNCHANGED)
        Message message = new Message(
                currentUserId,
                otherUserId,
                messageText,
                System.currentTimeMillis(),
                currentUserName
        );

        chatDbRef.push().setValue(message)
                .addOnSuccessListener(aVoid -> {
                    etMessage.setText("");

                    // ✅ 2. Call Gemini AFTER sending user message
                    try {
                        callGeminiAPI(messageText);
                    } catch (JSONException e) {
                        throw new RuntimeException(e);
                    }

                    // ✅ Existing notification logic (UNCHANGED)
                    if (currentUserName != null && !currentUserName.isEmpty()) {
                        NotificationHelper.sendNotification(
                                otherUserId,
                                "New message from " + currentUserName,
                                chatId,
                                "new_chat_message",
                                null
                        );
                    }
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(ChatActivity.this, "Failed to send message: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }

    private void callGeminiAPI(String userMessage) throws JSONException {

        OkHttpClient client = new OkHttpClient();

        JSONObject jsonBody = new JSONObject();
        JSONArray contents = new JSONArray();

        JSONObject content = new JSONObject();
        JSONArray parts = new JSONArray();

        JSONObject part = new JSONObject();
        part.put("text", userMessage);

        parts.put(part);
        content.put("parts", parts);
        contents.put(content);

        jsonBody.put("contents", contents);

        RequestBody body = RequestBody.create(
                jsonBody.toString(),
                MediaType.parse("application/json")
        );

        Request request = new Request.Builder()
                .url("https://generativelanguage.googleapis.com/v1beta/models/gemini-1.5-flash:generateContent?key=" + apiKey)
                .post(body)
                .build();

        client.newCall(request).enqueue(new Callback() {

            @Override
            public void onFailure(Call call, IOException e) {
                runOnUiThread(() ->
                        Toast.makeText(ChatActivity.this, "AI Error: " + e.getMessage(), Toast.LENGTH_SHORT).show()
                );
            }

            @Override
            public void onResponse(Call call, Response response) throws IOException {

                String res = response.body().string();
                Log.d("GEMINI_RESPONSE", res);

                if (!response.isSuccessful()) {
                    Log.e("GEMINI_ERROR", "Code: " + response.code() + " Response: " + res);
                    return;
                }

                try {
                    JSONObject obj = new JSONObject(res);

                    String reply = obj
                            .getJSONArray("candidates")
                            .getJSONObject(0)
                            .getJSONObject("content")
                            .getJSONArray("parts")
                            .getJSONObject(0)
                            .getString("text");

                    Message botMessage = new Message(
                            otherUserId,
                            currentUserId,
                            reply,
                            System.currentTimeMillis(),
                            "AI Assistant"
                    );

                    runOnUiThread(() -> chatDbRef.push().setValue(botMessage));

                } catch (Exception e) {
                    Log.e("PARSE_ERROR", e.getMessage());
                }
            }
        });
    }
    @Override
    protected void onPause() {
        super.onPause();
        if (messagesValueEventListener != null) {
            chatDbRef.removeEventListener(messagesValueEventListener);
            Log.d(TAG, "Removed Realtime Database message listener in onPause.");
        }
        if (chatRoomExistenceListener != null) {
            chatRoomRef.removeEventListener(chatRoomExistenceListener);
            Log.d(TAG, "Removed Realtime Database chat room existence listener in onPause.");
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        // The initialization flow should be robust enough, but if something was reset (e.g. from system kill)
        // and `currentUserName` is null (meaning initial fetch failed or was reset),
        // we should re-trigger the full initialization.
        if (currentUserId != null && otherUserId != null && currentUserName == null) {
            fetchCurrentUserNameAndInitializeChat();
        } else if (chatId != null && messagesValueEventListener == null) {
            // If chat ID is ready but messages listener is gone (e.g., after onPause), re-attach it.
            // We don't re-attach chatRoomExistenceListener here as it's a SingleValueEvent listener.
            listenForMessages();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (messagesValueEventListener != null) {
            chatDbRef.removeEventListener(messagesValueEventListener);
            Log.d(TAG, "Removed Realtime Database message listener in onDestroy.");
        }
        if (chatRoomExistenceListener != null) {
            chatRoomRef.removeEventListener(chatRoomExistenceListener);
            Log.d(TAG, "Removed Realtime Database chat room existence listener in onDestroy.");
        }
    }
}
