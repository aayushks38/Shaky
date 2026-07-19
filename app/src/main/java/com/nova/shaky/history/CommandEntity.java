package com.nova.shaky.history;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "commands_history")
public class CommandEntity {

    @PrimaryKey(autoGenerate = true)
    private int id;

    private String commandText;
    private String responseText;
    private long timestamp;
    private String resultType; // SUCCESS, APP_NOT_INSTALLED, COOLDOWN, ERROR, AI_FALLBACK

    public CommandEntity(String commandText, String responseText, long timestamp, String resultType) {
        this.commandText = commandText;
        this.responseText = responseText;
        this.timestamp = timestamp;
        this.resultType = resultType;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getCommandText() {
        return commandText;
    }

    public void setCommandText(String commandText) {
        this.commandText = commandText;
    }

    public String getResponseText() {
        return responseText;
    }

    public void setResponseText(String responseText) {
        this.responseText = responseText;
    }

    public long getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(long timestamp) {
        this.timestamp = timestamp;
    }

    public String getResultType() {
        return resultType;
    }

    public void setResultType(String resultType) {
        this.resultType = resultType;
    }
}
