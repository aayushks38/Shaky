package com.nova.shaky.commands;

public final class CommandResult {

    public enum Type {
        SUCCESS,
        APP_NOT_INSTALLED,
        ERROR,
        COOLDOWN,
        AI_FALLBACK
    }

    private final Type type;
    private final String responseText;
    private final String displayText;
    private final Runnable action;

    public CommandResult(Type type, String responseText, String displayText, Runnable action) {
        this.type = type;
        this.responseText = responseText;
        this.displayText = displayText;
        this.action = action;
    }

    public Type getType() {
        return type;
    }

    public String getResponseText() {
        return responseText;
    }

    public String getDisplayText() {
        return displayText;
    }

    public Runnable getAction() {
        return action;
    }

    public void executeAction() {
        if (action != null) {
            action.run();
        }
    }
}
