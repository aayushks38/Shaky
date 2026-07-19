package com.nova.shaky.ui;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.nova.shaky.BuildConfig;
import com.nova.shaky.R;
import com.nova.shaky.databinding.ActivityAboutBinding;

/**
 * About screen displaying application metadata and open-source library attribution.
 *
 * <p>No ViewModel is needed here — this screen only renders static build-time
 * and string-resource data.</p>
 */
public class AboutActivity extends AppCompatActivity {

    private ActivityAboutBinding binding;

    // ── Lifecycle ──────────────────────────────────────────────────

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        binding = ActivityAboutBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle(R.string.about_title);
        }

        populateContent();
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }

    // ── Content population ─────────────────────────────────────────

    /**
     * Fills all text views with version info from {@link BuildConfig} and string resources.
     */
    private void populateContent() {
        // Version badge in the header card
        binding.tvAppVersion.setText("Version " + BuildConfig.VERSION_NAME);

        // Info table rows
        binding.tvAppBuild.setText("Build " + BuildConfig.VERSION_CODE);
        binding.tvDeveloper.setText(getString(R.string.about_developer_name));
        binding.tvLicense.setText(getString(R.string.about_license_text));

        // Open-source library list
        binding.tvLibraries.setText(getString(R.string.about_libraries_text));
    }
}
