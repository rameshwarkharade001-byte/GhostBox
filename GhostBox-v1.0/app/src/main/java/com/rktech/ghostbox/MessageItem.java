package com.rktech.ghostbox;

public class MessageItem {
    public long id;
    public String appSource; // "WHATSAPP" or "INSTAGRAM"
    public String sender;
    public String message;
    public long timestamp;

    public MessageItem(long id, String appSource, String sender, String message, long timestamp) {
        this.id = id;
        this.appSource = appSource;
        this.sender = sender;
        this.message = message;
        this.timestamp = timestamp;
    }
}
