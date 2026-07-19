package com.nova.shaky.tts;

import android.content.Context;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;

import com.nova.shaky.model.AssistantSettings;
import com.nova.shaky.settings.SettingsManager;

import java.util.HashMap;
import java.util.Locale;

import timber.log.Timber;

public class TextToSpeechManager implements TextToSpeech.OnInitListener {

    public interface SpeechProgressListener {
        void onSpeechStarted();
        void onSpeechCompleted();
        void onSpeechError(String error);
    }

    private TextToSpeech tts;
    private boolean isInitialized = false;
    private final SettingsManager settingsManager;
    private SpeechProgressListener listener;
    private String textToSpeakAfterInit = null;

    public TextToSpeechManager(Context context) {
        this.settingsManager = new SettingsManager(context);
        this.tts = new TextToSpeech(context.getApplicationContext(), this);
    }

    public void setSpeechProgressListener(SpeechProgressListener listener) {
        this.listener = listener;
    }

    @Override
    public void onInit(int status) {
        if (status == TextToSpeech.SUCCESS) {
            int result = tts.setLanguage(Locale.getDefault());
            if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                Timber.e("Language default is not supported by TextToSpeech");
                tts.setLanguage(Locale.US); // Fallback to US English
            }

            // Apply saved speed and pitch settings
            AssistantSettings settings = settingsManager.getAssistantSettings();
            tts.setSpeechRate(settings.getSpeechRate());
            tts.setPitch(settings.getVoicePitch());

            isInitialized = true;
            Timber.i("TextToSpeech initialized successfully");

            setupProgressListener();

            // Speak queued text if any
            if (textToSpeakAfterInit != null) {
                speak(textToSpeakAfterInit);
                textToSpeakAfterInit = null;
            }
        } else {
            Timber.e("TextToSpeech initialization failed with status %d", status);
        }
    }

    private void setupProgressListener() {
        tts.setOnUtteranceProgressListener(new UtteranceProgressListener() {
            @Override
            public void onStart(String utteranceId) {
                Timber.d("TTS started speaking: %s", utteranceId);
                if (listener != null) {
                    listener.onSpeechStarted();
                }
            }

            @Override
            public void onDone(String utteranceId) {
                Timber.d("TTS completed speaking: %s", utteranceId);
                if (listener != null) {
                    listener.onSpeechCompleted();
                }
            }

            @Override
            public void onError(String utteranceId) {
                Timber.e("TTS speech error on utterance: %s", utteranceId);
                if (listener != null) {
                    listener.onSpeechError("Utterance speech error");
                }
            }
        });
    }

    public void speak(String text) {
        AssistantSettings settings = settingsManager.getAssistantSettings();
        if (!settings.isSpeakResponses()) {
            Timber.d("Speaking responses is disabled in settings. Skipping speech: %s", text);
            if (listener != null) {
                listener.onSpeechCompleted();
            }
            return;
        }

        if (!isInitialized) {
            Timber.w("TTS not initialized yet. Queuing text: %s", text);
            textToSpeakAfterInit = text;
            return;
        }

        // Apply dynamic settings before speech in case they changed
        tts.setSpeechRate(settings.getSpeechRate());
        tts.setPitch(settings.getVoicePitch());

        // Speak the text
        HashMap<String, String> params = new HashMap<>();
        params.put(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, "shaky_utterance");
        tts.speak(text, TextToSpeech.QUEUE_FLUSH, params);
        Timber.i("Speaking response: %s", text);
    }

    public void stop() {
        if (tts != null) {
            tts.stop();
        }
    }

    public void shutdown() {
        if (tts != null) {
            tts.stop();
            tts.shutdown();
            isInitialized = false;
            Timber.d("TextToSpeech manager shut down");
        }
    }
}
