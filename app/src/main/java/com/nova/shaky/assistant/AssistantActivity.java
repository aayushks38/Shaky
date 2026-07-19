package com.nova.shaky.assistant;

import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.view.View;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.nova.shaky.R;
import com.nova.shaky.databinding.ActivityAssistantBinding;

import java.util.Random;

import timber.log.Timber;

public class AssistantActivity extends AppCompatActivity {

    private ActivityAssistantBinding binding;
    private AssistantViewModel viewModel;
    private ConversationAdapter adapter;
    private Animation micPulseAnimation;
    private final Random random = new Random();

    // ── Permission Request Launcher ────────────────────────────────

    private final ActivityResultLauncher<String> recordAudioPermissionLauncher =
        registerForActivityResult(
            new ActivityResultContracts.RequestPermission(),
            granted -> {
                if (granted) {
                    Timber.i("Record Audio permission granted.");
                    viewModel.startListening();
                } else {
                    Timber.w("Record Audio permission denied.");
                    Toast.makeText(this, getString(R.string.error_audio_permission_denied), Toast.LENGTH_LONG).show();
                    viewModel.handlePermissionDenied();
                }
            }
        );

    // ── Lifecycle ──────────────────────────────────────────────────

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        binding = ActivityAssistantBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        viewModel = new ViewModelProvider(this).get(AssistantViewModel.class);

        setupRecyclerView();
        setupListeners();
        setupAnimations();
        observeViewModel();

        // Check permission and initiate assistant greeting
        checkPermissionAndStart();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (binding.viewMicPulse != null) {
            binding.viewMicPulse.clearAnimation();
        }
    }

    // ── Setup ──────────────────────────────────────────────────────

    private void setupRecyclerView() {
        adapter = new ConversationAdapter();
        binding.rvConversation.setLayoutManager(new LinearLayoutManager(this));
        binding.rvConversation.setAdapter(adapter);
    }

    private void setupListeners() {
        binding.btnCloseAssistant.setOnClickListener(v -> finish());

        binding.fabMic.setOnClickListener(v -> {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                viewModel.toggleListening();
            } else {
                recordAudioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO);
            }
        });

        binding.btnStopListening.setOnClickListener(v -> viewModel.stopListening());
    }

    private void setupAnimations() {
        micPulseAnimation = AnimationUtils.loadAnimation(this, R.anim.mic_pulse);
    }

    private void checkPermissionAndStart() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
            viewModel.start();
        } else {
            // Initiate VM start (greeting) anyway; TTS will work.
            // When mic tries to start, permission will be requested.
            viewModel.start();
            recordAudioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO);
        }
    }

    // ── Observers ──────────────────────────────────────────────────

    private void observeViewModel() {
        // Observer Assistant States
        viewModel.getCurrentState().observe(this, this::handleStateChange);

        // Live transcription text
        viewModel.getTranscriptionText().observe(this, text -> {
            if (text != null) {
                binding.tvTranscription.setText(text);
            }
        });

        // Chat bubble lists
        viewModel.getConversationItems().observe(this, items -> {
            if (items != null) {
                adapter.setMessages(items);
                if (adapter.getItemCount() > 0) {
                    binding.rvConversation.smoothScrollToPosition(adapter.getItemCount() - 1);
                }
            }
        });

        // Audio Rms input levels -> animate equalizer waves
        viewModel.getSpeechRms().observe(this, rms -> {
            if (viewModel.getCurrentState().getValue() == AssistantViewModel.State.LISTENING) {
                animateEqualizer(rms);
            }
        });
    }

    // ── UI States handler ──────────────────────────────────────────

    private void handleStateChange(AssistantViewModel.State state) {
        if (state == null) return;

        Timber.d("UI State changed to: %s", state);

        switch (state) {
            case GREETING:
                binding.tvAssistantStatus.setText(R.string.assistant_status_idle);
                stopMicPulse();
                binding.layoutWaveBars.setVisibility(View.GONE);
                binding.btnStopListening.setVisibility(View.GONE);
                break;

            case LISTENING:
                binding.tvAssistantStatus.setText(R.string.assistant_status_listening);
                startMicPulse();
                binding.layoutWaveBars.setVisibility(View.VISIBLE);
                binding.btnStopListening.setVisibility(View.VISIBLE);
                break;

            case PROCESSING:
                binding.tvAssistantStatus.setText(R.string.assistant_status_processing);
                stopMicPulse();
                binding.layoutWaveBars.setVisibility(View.GONE);
                binding.btnStopListening.setVisibility(View.GONE);
                break;

            case SPEAKING:
                binding.tvAssistantStatus.setText(R.string.assistant_status_speaking);
                stopMicPulse();
                binding.layoutWaveBars.setVisibility(View.GONE);
                binding.btnStopListening.setVisibility(View.GONE);
                break;

            case IDLE:
                binding.tvAssistantStatus.setText(R.string.assistant_status_idle);
                stopMicPulse();
                binding.layoutWaveBars.setVisibility(View.GONE);
                binding.btnStopListening.setVisibility(View.GONE);
                break;
        }
    }

    // ── Animation Controllers ──────────────────────────────────────

    private void startMicPulse() {
        binding.viewMicPulse.setVisibility(View.VISIBLE);
        binding.viewMicPulse.startAnimation(micPulseAnimation);
    }

    private void stopMicPulse() {
        binding.viewMicPulse.clearAnimation();
        binding.viewMicPulse.setVisibility(View.GONE);
    }

    private void animateEqualizer(float rmsdB) {
        // Normalize sound level from rms to positive values for animation scale
        float rms = Math.max(0.0f, rmsdB);

        // Add small random noise to make the bars feel alive even during speech gaps
        float noise1 = random.nextFloat() * 0.2f;
        float noise2 = random.nextFloat() * 0.2f;
        float noise3 = random.nextFloat() * 0.2f;
        float noise4 = random.nextFloat() * 0.2f;
        float noise5 = random.nextFloat() * 0.2f;

        binding.waveBar1.animate().scaleY(1.0f + (rms * 0.25f) + noise1).setDuration(80).start();
        binding.waveBar2.animate().scaleY(1.0f + (rms * 0.35f) + noise2).setDuration(80).start();
        binding.waveBar3.animate().scaleY(1.0f + (rms * 0.20f) + noise3).setDuration(80).start();
        binding.waveBar4.animate().scaleY(1.0f + (rms * 0.40f) + noise4).setDuration(80).start();
        binding.waveBar5.animate().scaleY(1.0f + (rms * 0.30f) + noise5).setDuration(80).start();
    }
}
