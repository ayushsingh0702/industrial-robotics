package com.example.robopath.model;

public class Alert {
    public enum Type { INFO, WARNING, COLLISION }

    private String message;
    private Type type;
    private long timestamp;

    public Alert() {}

    public Alert(String message, Type type, long timestamp) {
        this.message = message;
        this.type = type;
        this.timestamp = timestamp;
    }

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }

    public Type getType() { return type; }
    public void setType(Type type) { this.type = type; }

    public long getTimestamp() { return timestamp; }
    public void setTimestamp(long timestamp) { this.timestamp = timestamp; }
}
