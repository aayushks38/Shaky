package com.nova.shaky.commands;

import android.content.Context;

import timber.log.Timber;

public class CommandRouter {

    private final LocalCommandProcessor localProcessor;
    private final AIManager aiProcessor;

    public CommandRouter() {
        this.localProcessor = new LocalCommandProcessor();
        this.aiProcessor = new AICommandProcessor();
    }

    public void routeCommand(Context context, String input, AIResponseCallback callback) {
        Timber.i("Routing command: %s", input);
        CommandResult localResult = localProcessor.process(context, input, null);
        if (localResult != null) {
            Timber.i("Command processed locally: %s", localResult.getDisplayText());
            if (callback != null) {
                callback.onResponse(localResult);
            }
        } else {
            Timber.i("Command not recognized locally. Handing over to AI processor.");
            aiProcessor.processCommand(context, input, callback);
        }
    }
}
