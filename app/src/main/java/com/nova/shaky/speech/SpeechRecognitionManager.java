package com.nova.shaky.speech;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;

import java.util.ArrayList;

import timber.log.Timber;

public class SpeechRecognitionManager implements RecognitionListener {

    private final SpeechRecognizer speechRecognizer;
    private final Intent recognizerIntent;
    private SpeechCallback callback;
    private boolean isListening = false;

    public SpeechRecognitionManager(Context context) {
        this.speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context.getApplicationContext());
        this.speechRecognizer.setRecognitionListener(this);

        this.recognizerIntent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        this.recognizerIntent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        this.recognizerIntent.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true);
        this.recognizerIntent.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3);
    }

    public void setSpeechCallback(SpeechCallback callback) {
        this.callback = callback;
    }

    public void startListening() {
        if (isListening) return;
        isListening = true;
        speechRecognizer.startListening(recognizerIntent);
        if (callback != null) {
            callback.onListeningStarted();
        }
        Timber.i("SpeechRecognizer started listening");
    }

    public void stopListening() {
        if (!isListening) return;
        isListening = false;
        speechRecognizer.stopListening();
        if (callback != null) {
            callback.onListeningStopped();
        }
        Timber.i("SpeechRecognizer stopped listening");
    }

    public void cancel() {
        isListening = false;
        speechRecognizer.cancel();
        if (callback != null) {
            callback.onListeningStopped();
        }
        Timber.i("SpeechRecognizer cancelled");
    }

    public void destroy() {
        speechRecognizer.destroy();
        Timber.d("SpeechRecognizer destroyed");
    }

    // ── RecognitionListener Callbacks ────────────────────────────────

    @Override
    public void onReadyForSpeech(Bundle params) {
        Timber.d("SpeechRecognizer: ready for speech");
    }

    @Override
    public void onBeginningOfSpeech() {
        Timber.d("SpeechRecognizer: beginning of speech");
    }

    @Override
    public void onRmsChanged(float rmsdB) {
        if (callback != null) {
            callback.onSpeechRmsChanged(rmsdB);
        }
    }

    @Override
    public void onBufferReceived(byte[] buffer) {
        // No implementation needed
    }

    @Override
    public void onEndOfSpeech() {
        Timber.d("SpeechRecognizer: end of speech");
        isListening = false;
        if (callback != null) {
            callback.onListeningStopped();
        }
    }

    @Override
    public void onError(int error) {
        isListening = false;
        String errorMsg;
        switch (error) {
            case SpeechRecognizer.ERROR_AUDIO:
                errorMsg = "Audio recording error";
                break;
            case SpeechRecognizer.ERROR_CLIENT:
                errorMsg = "Client side error";
                break;
            case SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS:
                errorMsg = "Insufficient permissions";
                break;
            case SpeechRecognizer.ERROR_NETWORK:
                errorMsg = "Network error";
                break;
            case SpeechRecognizer.ERROR_NETWORK_TIMEOUT:
                errorMsg = "Network timeout";
                break;
            case SpeechRecognizer.ERROR_NO_MATCH:
                errorMsg = "No speech recognized. Please speak clearly.";
                break;
            case SpeechRecognizer.ERROR_RECOGNIZER_BUSY:
                errorMsg = "Speech recognizer is busy";
                break;
            case SpeechRecognizer.ERROR_SERVER:
                errorMsg = "Server error";
                break;
            case SpeechRecognizer.ERROR_SPEECH_TIMEOUT:
                errorMsg = "Speech input timeout";
                break;
            default:
                errorMsg = "Speech recognition failed";
                break;
        }

        Timber.e("SpeechRecognizer error: %s (%d)", errorMsg, error);
        if (callback != null) {
            callback.onRecognitionError(errorMsg);
        }
    }

    @Override
    public void onResults(Bundle results) {
        isListening = false;
        ArrayList<String> matches = results.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
        if (matches != null && !matches.isEmpty()) {
            String finalText = matches.get(0);
            Timber.i("SpeechRecognizer final result: %s", finalText);
            if (callback != null) {
                callback.onFinalTranscription(finalText);
            }
        } else {
            if (callback != null) {
                callback.onRecognitionError("No speech recognized");
            }
        }
    }

    @Override
    public void onPartialResults(Bundle partialResults) {
        ArrayList<String> matches = partialResults.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
        if (matches != null && !matches.isEmpty()) {
            String partialText = matches.get(0);
            Timber.d("SpeechRecognizer partial result: %s", partialText);
            if (callback != null) {
                callback.onPartialTranscription(partialText);
            }
        }
    }

    @Override
    public void onEvent(int eventType, Bundle params) {
        // No implementation needed
    }
}
