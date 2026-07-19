package com.nova.shaky.commands;

public interface AIResponseCallback {
    void onResponse(CommandResult result);
    void onError(String errorMsg);
}
