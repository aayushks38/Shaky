package com.nova.shaky.commands;

import android.content.Context;

public interface AIManager {
    void processCommand(Context context, String input, AIResponseCallback callback);
}
