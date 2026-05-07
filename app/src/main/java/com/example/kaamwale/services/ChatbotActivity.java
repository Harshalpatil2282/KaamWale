package com.example.kaamwale.services;

import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.kaamwale.R;
import com.example.kaamwale.adapters.ChatAdapter;
import com.example.kaamwale.models.ChatMessage;
import com.google.android.material.button.MaterialButton;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

public class ChatbotActivity extends AppCompatActivity {
    private static final String TAG = "ChatbotActivity";

    // Replace with your actual Gemini API key
    private static final String GEMINI_API_KEY = "AIzaSyAwkjkNJaCQ02hMkwG4OCurWG_fEkyK-eA";
    private static final String GEMINI_API_URL =
            "https://generativelanguage.googleapis.com/v1/models/gemini-1.5-flash:generateContent?key=" + GEMINI_API_KEY;

    private RecyclerView recyclerViewChat;
    private EditText etMessage;
    private MaterialButton btnSend;
    private ImageView btnVoiceInput;

    private ChatAdapter chatAdapter;
    private List<ChatMessage> messageList;
    private OkHttpClient client;

    private String selectedCategory = "General"; // Can be set based on user selection

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_chatbot);

        // Setup Toolbar
        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("AI Assistant");
        }

        // Initialize views
        recyclerViewChat = findViewById(R.id.recyclerViewChat);
        etMessage = findViewById(R.id.etMessage);
        btnSend = findViewById(R.id.btnSend);
        btnVoiceInput = findViewById(R.id.btnVoiceInput);

        // Initialize message list and adapter
        messageList = new ArrayList<>();
        chatAdapter = new ChatAdapter(messageList);

        recyclerViewChat.setLayoutManager(new LinearLayoutManager(this));
        recyclerViewChat.setAdapter(chatAdapter);

        // Initialize OkHttp client
        client = new OkHttpClient();

        // Get category from intent (if passed)
        String category = getIntent().getStringExtra("category");
        if (category != null && !category.isEmpty()) {
            selectedCategory = category;
            if (getSupportActionBar() != null) {
                getSupportActionBar().setTitle(category + " AI Assistant");
            }
        }

        // Setup listeners
        btnSend.setOnClickListener(v -> sendMessage());

        // Optional: Voice input (can be implemented later)
        btnVoiceInput.setOnClickListener(v -> {
            Toast.makeText(this, "Voice input coming soon!", Toast.LENGTH_SHORT).show();
        });

        // Show welcome message
        showWelcomeMessage();
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }

    private void showWelcomeMessage() {
        String welcomeText = "Hello! I'm your AI assistant specialized in " + selectedCategory + " services.\n\n" +
                "I can help you with:\n" +
                "• Understanding common problems\n" +
                "• Basic troubleshooting steps\n" +
                "• Safety tips and precautions\n" +
                "• Guidance before calling a professional\n\n" +
                "How can I assist you today?";

        addMessage(welcomeText, false);
    }

    private void sendMessage() {
        String userMessage = etMessage.getText().toString().trim();

        if (userMessage.isEmpty()) {
            Toast.makeText(this, "Please enter a message", Toast.LENGTH_SHORT).show();
            return;
        }

        // Add user message to chat
        addMessage(userMessage, true);

        // Clear input
        etMessage.setText("");

        // Disable send button while processing
        btnSend.setEnabled(false);
        btnSend.setText("Thinking...");

        // Send to Gemini API
        sendToGeminiAPI(userMessage);
    }

    private void sendToGeminiAPI(String userMessage) {
        // Create system prompt based on category
        String systemPrompt = createSystemPrompt(selectedCategory);

        // Combine system prompt with user message
        String fullPrompt = systemPrompt + "\n\nUser Question: " + userMessage;

        try {
            // Create JSON request body
            JSONObject requestBody = new JSONObject();
            JSONArray contents = new JSONArray();
            JSONObject content = new JSONObject();
            JSONArray parts = new JSONArray();
            JSONObject part = new JSONObject();

            part.put("text", fullPrompt);
            parts.put(part);
            content.put("parts", parts);
            contents.put(content);
            requestBody.put("contents", contents);

            // Create request
            RequestBody body = RequestBody.create(
                    requestBody.toString(),
                    MediaType.parse("application/json")
            );

            Request request = new Request.Builder()
                    .url(GEMINI_API_URL)
                    .post(body)
                    .addHeader("Content-Type", "application/json")
                    .build();

            // Send async request
            client.newCall(request).enqueue(new Callback() {
                @Override
                public void onFailure(Call call, IOException e) {
                    Log.e(TAG, "API call failed", e);
                    runOnUiThread(() -> {
                        addMessage("Sorry, I'm having trouble connecting. Please check your internet connection and try again.", false);
                        resetSendButton();
                    });
                }

                @Override
                public void onResponse(Call call, Response response) throws IOException {
                    if (response.isSuccessful()) {
                        try {
                            String responseBody = response.body().string();
                            String botReply = parseGeminiResponse(responseBody);

                            runOnUiThread(() -> {
                                addMessage(botReply, false);
                                resetSendButton();
                            });
                        } catch (JSONException e) {
                            Log.e(TAG, "Error parsing response", e);
                            runOnUiThread(() -> {
                                addMessage("Sorry, I couldn't process that. Please try again.", false);
                                resetSendButton();
                            });
                        }
                    } else {
                        Log.e(TAG, "API error: " + response.code() + " - " + response.message());
                        runOnUiThread(() -> {
                            addMessage("Sorry, I encountered an error. Please try again later.", false);
                            resetSendButton();
                        });
                    }
                }
            });

        } catch (JSONException e) {
            Log.e(TAG, "Error creating request", e);
            addMessage("Sorry, there was an error. Please try again.", false);
            resetSendButton();
        }
    }

    private String parseGeminiResponse(String responseBody) throws JSONException {
        JSONObject jsonResponse = new JSONObject(responseBody);
        JSONArray candidates = jsonResponse.getJSONArray("candidates");

        if (candidates.length() > 0) {
            JSONObject candidate = candidates.getJSONObject(0);
            JSONObject content = candidate.getJSONObject("content");
            JSONArray parts = content.getJSONArray("parts");

            if (parts.length() > 0) {
                JSONObject part = parts.getJSONObject(0);
                return part.getString("text");
            }
        }

        return "I couldn't generate a response. Please try again.";
    }

    private String createSystemPrompt(String category) {
        String basePrompt = "You are a helpful AI assistant specialized in " + category + " services. " +
                "You provide practical advice, safety tips, and basic troubleshooting guidance. " +
                "You help users understand common problems before they call a professional. " +
                "Always prioritize safety and recommend calling a professional for complex or dangerous issues. " +
                "Keep your responses clear, concise, and easy to understand. " +
                "Use bullet points when listing steps or multiple solutions.";

        // Add category-specific guidance
        switch (category.toLowerCase()) {
            case "electrician":
                return basePrompt + "\n\nFor electrical issues, always emphasize safety first. " +
                        "Never advise DIY work on live circuits. Explain warning signs, when to call emergency services, " +
                        "and basic concepts like circuit breakers, fuses, and electrical panels. " +
                        "Help users understand what's urgent vs what can wait.";

            case "plumber":
                return basePrompt + "\n\nFor plumbing issues, help users identify leaks, blockages, and water pressure problems. " +
                        "Explain how to shut off water valves in emergencies. Provide tips on preventing common issues. " +
                        "Distinguish between DIY-fixable problems and those needing professional help.";

            case "carpenter":
                return basePrompt + "\n\nFor carpentry work, help users understand wood types, basic repairs, " +
                        "furniture maintenance, and when structural work needs a professional. " +
                        "Provide tips on tool selection and safety precautions.";

            case "cleaner":
                return basePrompt + "\n\nFor cleaning services, provide tips on stain removal, cleaning products for different surfaces, " +
                        "organizing spaces, and maintaining cleanliness. Suggest eco-friendly alternatives when possible.";

            case "tutor":
                return basePrompt + "\n\nFor educational support, help with study techniques, learning strategies, " +
                        "time management, and understanding difficult concepts. Provide motivational advice and exam preparation tips.";

            case "technician":
                return basePrompt + "\n\nFor technical issues, help troubleshoot common device problems, " +
                        "explain basic maintenance, and guide users on when to seek professional repair vs replacement.";

            default:
                return basePrompt + "\n\nProvide general home maintenance advice and help users determine what type of professional they need.";
        }
    }

    private void addMessage(String text, boolean isUser) {
        ChatMessage message = new ChatMessage(text, isUser, System.currentTimeMillis());
        messageList.add(message);
        chatAdapter.notifyItemInserted(messageList.size() - 1);
        recyclerViewChat.smoothScrollToPosition(messageList.size() - 1);
    }

    private void resetSendButton() {
        btnSend.setEnabled(true);
        btnSend.setText("Send");
    }
}