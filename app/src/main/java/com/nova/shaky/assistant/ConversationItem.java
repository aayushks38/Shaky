package com.nova.shaky.assistant;

public final class ConversationItem {

    public enum Sender {
        USER,
        ASSISTANT
    }

    private final String text;
    private final Sender sender;
    private final long timestamp;

    public ConversationItem(String text, Sender sender) {
        this.text = text;
        this.sender = sender;
        this.timestamp = System.currentTimeMillis();
    }

    public String getText() {
        return text;
    }

    public Sender getSender() {
        return sender;
    }

    public long getTimestamp() {
        return timestamp;
    }
}
