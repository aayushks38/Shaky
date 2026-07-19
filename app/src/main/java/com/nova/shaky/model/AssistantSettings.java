package com.nova.shaky.model;

/**
 * Immutable configuration snapshot for the Shaky Assistant.
 */
public final class AssistantSettings {

    private final boolean assistantEnabled;
    private final float speechRate;
    private final float voicePitch;
    private final boolean autoListen;
    private final boolean speakResponses;
    private final String preferredVoice;
    private final String futureAiProvider;

    public AssistantSettings(boolean assistantEnabled,
                             float speechRate,
                             float voicePitch,
                             boolean autoListen,
                             boolean speakResponses,
                             String preferredVoice,
                             String futureAiProvider) {
        this.assistantEnabled = assistantEnabled;
        this.speechRate = speechRate;
        this.voicePitch = voicePitch;
        this.autoListen = autoListen;
        this.speakResponses = speakResponses;
        this.preferredVoice = preferredVoice;
        this.futureAiProvider = futureAiProvider;
    }

    public static AssistantSettings defaults() {
        return new AssistantSettings(
            true,       // assistantEnabled
            1.0f,       // speechRate
            1.0f,       // voicePitch
            true,       // autoListen
            true,       // speakResponses
            "",         // preferredVoice (default/empty matches system default)
            "Local Only"// futureAiProvider
        );
    }

    public boolean isAssistantEnabled() {
        return assistantEnabled;
    }

    public float getSpeechRate() {
        return speechRate;
    }

    public float getVoicePitch() {
        return voicePitch;
    }

    public boolean isAutoListen() {
        return autoListen;
    }

    public boolean isSpeakResponses() {
        return speakResponses;
    }

    public String getPreferredVoice() {
        return preferredVoice;
    }

    public String getFutureAiProvider() {
        return futureAiProvider;
    }
}
