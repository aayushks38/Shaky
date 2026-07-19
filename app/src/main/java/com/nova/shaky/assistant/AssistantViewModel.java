package com.nova.shaky.assistant;

import android.app.Application;
import android.content.Context;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.nova.shaky.commands.AIResponseCallback;
import com.nova.shaky.commands.CommandResult;
import com.nova.shaky.commands.CommandRouter;
import com.nova.shaky.history.CommandEntity;
import com.nova.shaky.history.CommandHistoryRepository;
import com.nova.shaky.model.AssistantSettings;
import com.nova.shaky.settings.SettingsManager;
import com.nova.shaky.speech.SpeechCallback;
import com.nova.shaky.speech.SpeechRecognitionManager;
import com.nova.shaky.tts.TextToSpeechManager;

import java.util.ArrayList;
import java.util.List;

import timber.log.Timber;

public class AssistantViewModel extends AndroidViewModel implements SpeechCallback, TextToSpeechManager.SpeechProgressListener {

    public enum State {
        GREETING,
        LISTENING,
        PROCESSING,
        SPEAKING,
        IDLE
    }

    private final MutableLiveData<State> currentState = new MutableLiveData<>(State.IDLE);
    private final MutableLiveData<String> transcriptionText = new MutableLiveData<>("");
    private final MutableLiveData<List<ConversationItem>> conversationItems = new MutableLiveData<>(new ArrayList<>());
    private final MutableLiveData<Float> speechRms = new MutableLiveData<>(0.0f);

    private final SettingsManager settingsManager;
    private final CommandHistoryRepository historyRepository;
    private final CommandRouter commandRouter;

    private SpeechRecognitionManager speechManager;
    private TextToSpeechManager ttsManager;

    private boolean isListeningRequested = false;

    public AssistantViewModel(@NonNull Application application) {
        super(application);

        settingsManager = new SettingsManager(application);
        historyRepository = new CommandHistoryRepository(application);
        commandRouter = new CommandRouter();

        initSpeechAndTts(application);
    }

    private void initSpeechAndTts(Context context) {
        speechManager = new SpeechRecognitionManager(context);
        speechManager.setSpeechCallback(this);

        ttsManager = new TextToSpeechManager(context);
        ttsManager.setSpeechProgressListener(this);
    }

    public LiveData<State> getCurrentState() {
        return currentState;
    }

    public LiveData<String> getTranscriptionText() {
        return transcriptionText;
    }

    public LiveData<List<ConversationItem>> getConversationItems() {
        return conversationItems;
    }

    public LiveData<Float> getSpeechRms() {
        return speechRms;
    }

    // ── Public Commands ────────────────────────────────────────────

    public void start() {
        currentState.setValue(State.GREETING);
        transcriptionText.setValue("How can I help you?");

        // Add greeting to bubbles
        addConversationBubble("Hi, I'm Shaky. How can I help you?", ConversationItem.Sender.ASSISTANT);

        // Speak the greeting
        ttsManager.speak("Hi, I'm Shaky. How can I help you?");
    }

    public void toggleListening() {
        if (currentState.getValue() == State.LISTENING) {
            stopListening();
        } else {
            startListening();
        }
    }

    public void startListening() {
        isListeningRequested = true;
        ttsManager.stop(); // Interrupt speaking if any
        speechManager.startListening();
        currentState.setValue(State.LISTENING);
    }

    public void stopListening() {
        isListeningRequested = false;
        speechManager.stopListening();
        currentState.setValue(State.IDLE);
    }

    public void handlePermissionDenied() {
        addConversationBubble("Microphone permission is required to listen to your voice.", ConversationItem.Sender.ASSISTANT);
        ttsManager.speak("Microphone permission is required to listen to your voice.");
        currentState.setValue(State.IDLE);
    }

    // ── SpeechCallback ─────────────────────────────────────────────

    @Override
    public void onListeningStarted() {
        currentState.postValue(State.LISTENING);
        transcriptionText.postValue("Listening...");
    }

    @Override
    public void onListeningStopped() {
        speechRms.postValue(0.0f);
        if (currentState.getValue() == State.LISTENING) {
            currentState.postValue(State.IDLE);
        }
    }

    @Override
    public void onSpeechRmsChanged(float rmsdB) {
        speechRms.postValue(rmsdB);
    }

    @Override
    public void onPartialTranscription(String partialText) {
        transcriptionText.postValue(partialText);
    }

    @Override
    public void onFinalTranscription(String finalText) {
        transcriptionText.postValue(finalText);
        addConversationBubble(finalText, ConversationItem.Sender.USER);

        // Transition to processing state
        currentState.postValue(State.PROCESSING);

        // Process the command
        commandRouter.routeCommand(getApplication(), finalText, new AIResponseCallback() {
            @Override
            public void onResponse(CommandResult result) {
                handleCommandResult(finalText, result);
            }

            @Override
            public void onError(String errorMsg) {
                Timber.e("Command route error: %s", errorMsg);
                CommandResult errorResult = new CommandResult(
                    CommandResult.Type.ERROR,
                    "An error occurred while processing the command.",
                    "An error occurred.",
                    null
                );
                handleCommandResult(finalText, errorResult);
            }
        });
    }

    @Override
    public void onRecognitionError(String errorMsg) {
        transcriptionText.postValue(errorMsg);
        addConversationBubble(errorMsg, ConversationItem.Sender.ASSISTANT);
        ttsManager.speak(errorMsg);
        currentState.postValue(State.IDLE);
    }

    // ── Command Result Handler ──────────────────────────────────────

    private void handleCommandResult(String rawCommand, CommandResult result) {
        // Post responses to screen and speaker
        addConversationBubble(result.getDisplayText(), ConversationItem.Sender.ASSISTANT);
        transcriptionText.postValue(result.getResponseText());

        currentState.postValue(State.SPEAKING);
        ttsManager.speak(result.getResponseText());

        // Perform the device action (like open app, toggle torch)
        result.executeAction();

        // Write command execution to Room database history
        CommandEntity entity = new CommandEntity(
            rawCommand,
            result.getDisplayText(),
            System.currentTimeMillis(),
            result.getType().name()
        );
        historyRepository.insertCommand(entity);
    }

    // ── TextToSpeechManager.SpeechProgressListener ───────────────────

    @Override
    public void onSpeechStarted() {
        if (currentState.getValue() != State.GREETING) {
            currentState.postValue(State.SPEAKING);
        }
    }

    @Override
    public void onSpeechCompleted() {
        AssistantSettings settings = settingsManager.getAssistantSettings();
        if (settings.isAutoListen() && (currentState.getValue() == State.GREETING || currentState.getValue() == State.SPEAKING)) {
            // Auto listen when done speaking
            startListening();
        } else {
            currentState.postValue(State.IDLE);
        }
    }

    @Override
    public void onSpeechError(String error) {
        Timber.e("TTS progress error: %s", error);
        currentState.postValue(State.IDLE);
    }

    // ── Helpers ────────────────────────────────────────────────────

    private void addConversationBubble(String text, ConversationItem.Sender sender) {
        List<ConversationItem> currentList = conversationItems.getValue();
        if (currentList == null) {
            currentList = new ArrayList<>();
        }
        currentList.add(new ConversationItem(text, sender));
        conversationItems.postValue(currentList);
    }

    // ── Lifecycle Cleanup ──────────────────────────────────────────

    @Override
    protected void onCleared() {
        super.onCleared();
        if (speechManager != null) {
            speechManager.destroy();
        }
        if (ttsManager != null) {
            ttsManager.shutdown();
        }
    }
}
