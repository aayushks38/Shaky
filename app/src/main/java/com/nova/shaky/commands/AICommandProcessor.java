package com.nova.shaky.commands;

import android.content.Context;

import timber.log.Timber;

public class AICommandProcessor implements AIManager {

    @Override
    public void processCommand(Context context, String input, AIResponseCallback callback) {
        Timber.d("AICommandProcessor: processing command via placeholder: %s", input);
        if (callback != null) {
            // For now, return the required static message: "I'm still learning that."
            CommandResult result = new CommandResult(
                CommandResult.Type.AI_FALLBACK,
                "I'm still learning that.",
                "\"" + input + "\"\n\nI'm still learning that.",
                null
            );
            callback.onResponse(result);
        }
    }
}
