package com.nova.shaky.speech;

public interface SpeechCallback {
    void onListeningStarted();
    void onListeningStopped();
    void onSpeechRmsChanged(float rmsdB);
    void onPartialTranscription(String partialText);
    void onFinalTranscription(String finalText);
    void onRecognitionError(String errorMsg);
}
