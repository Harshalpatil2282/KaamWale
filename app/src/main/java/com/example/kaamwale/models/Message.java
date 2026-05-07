package com.example.kaamwale.models;

public class Message {
    private String senderId;
    private String receiverId; // Can be useful for direct messages
    private String text;
    private long timestamp;
    private String senderName; // To display in chat

    public Message() {}

    public Message(String senderId, String receiverId, String text, long timestamp, String senderName) {
        this.senderId = senderId;
        this.receiverId = receiverId;
        this.text = text;
        this.timestamp = timestamp;
        this.senderName = senderName;
    }

    public String getSenderId() { return senderId; }
    public void setSenderId(String senderId) { this.senderId = senderId; }
    public String getReceiverId() { return receiverId; }
    public void setReceiverId(String receiverId) { this.receiverId = receiverId; }
    public String getText() { return text; }
    public void setText(String text) { this.text = text; }
    public long getTimestamp() { return timestamp; }
    public void setTimestamp(long timestamp) { this.timestamp = timestamp; }
    public String getSenderName() { return senderName; }
    public void setSenderName(String senderName) { this.senderName = senderName; }
}
