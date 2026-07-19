package com.nova.shaky;

import com.nova.shaky.model.AppMapping;
import com.nova.shaky.model.LaunchResult;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.junit.runners.JUnit4;

import static org.junit.Assert.*;

/**
 * Unit tests for the launcher layer (pure Java, no Android context required).
 *
 * <p>Tests cover:
 * <ul>
 *   <li>{@link AppMapping} — shake count registry</li>
 *   <li>{@link LaunchResult} — result type hierarchy</li>
 * </ul>
 * </p>
 *
 * <p>Full {@link com.nova.shaky.launcher.AppLauncher} integration tests
 * (which require a real {@link android.content.Context}) should be written
 * as instrumented tests using Espresso or Robolectric.</p>
 */
@RunWith(JUnit4.class)
public class AppLauncherTest {

    // ── AppMapping — hasAction ─────────────────────────────────────

    @Test
    public void hasAction_returnsTrueFor2Shakes() {
        assertTrue(AppMapping.hasAction(2));
    }

    @Test
    public void hasAction_returnsTrueFor3Shakes() {
        assertTrue(AppMapping.hasAction(3));
    }

    @Test
    public void hasAction_returnsTrueFor4Shakes() {
        assertTrue(AppMapping.hasAction(4));
    }

    @Test
    public void hasAction_returnsFalseFor0Shakes() {
        assertFalse("Count 0 must not have an action", AppMapping.hasAction(0));
    }

    @Test
    public void hasAction_returnsFalseFor1Shake() {
        assertFalse("Single shake must be ignored per spec", AppMapping.hasAction(1));
    }

    @Test
    public void hasAction_returnsTrueFor5Shakes() {
        assertTrue("Count 5 is assistant", AppMapping.hasAction(5));
    }

    @Test
    public void hasAction_returnsFalseForNegativeCounts() {
        assertFalse(AppMapping.hasAction(-1));
    }

    // ── AppMapping — getAppNameForShakeCount ───────────────────────

    @Test
    public void appName_2shakes_isGitam() {
        assertEquals(AppMapping.APP_NAME_GITAM,
                AppMapping.getAppNameForShakeCount(2));
    }

    @Test
    public void appName_3shakes_isWhatsApp() {
        assertEquals(AppMapping.APP_NAME_WHATSAPP,
                AppMapping.getAppNameForShakeCount(3));
    }

    @Test
    public void appName_4shakes_isSpotify() {
        assertEquals(AppMapping.APP_NAME_SPOTIFY,
                AppMapping.getAppNameForShakeCount(4));
    }

    @Test
    public void appName_5shakes_isAssistant() {
        assertEquals(AppMapping.APP_NAME_ASSISTANT,
                AppMapping.getAppNameForShakeCount(5));
    }

    @Test
    public void appName_unknownCount_returnsUnknown() {
        assertEquals("Unknown", AppMapping.getAppNameForShakeCount(99));
    }

    // ── AppMapping — package names ─────────────────────────────────

    @Test
    public void whatsAppPackage_isCorrect() {
        assertEquals("com.whatsapp", AppMapping.PACKAGE_WHATSAPP);
    }

    @Test
    public void spotifyPackage_isCorrect() {
        assertEquals("com.spotify.music", AppMapping.PACKAGE_SPOTIFY);
    }

    @Test
    public void gitamPackages_notEmpty() {
        assertNotNull(AppMapping.PACKAGES_GITAM);
        assertTrue("Must have at least one GITAM package",
                AppMapping.PACKAGES_GITAM.length > 0);
    }

    @Test
    public void gitamPackages_noNullEntries() {
        for (String pkg : AppMapping.PACKAGES_GITAM) {
            assertNotNull("Package entry must not be null", pkg);
            assertFalse("Package entry must not be empty", pkg.isEmpty());
        }
    }

    // ── LaunchResult — Success ─────────────────────────────────────

    @Test
    public void launchResult_success_instanceCheck() {
        LaunchResult result = new LaunchResult.Success("WhatsApp");
        assertTrue(result instanceof LaunchResult.Success);
    }

    @Test
    public void launchResult_success_getAppName() {
        LaunchResult.Success result = new LaunchResult.Success("WhatsApp");
        assertEquals("WhatsApp", result.getAppName());
    }

    // ── LaunchResult — AppNotInstalled ─────────────────────────────

    @Test
    public void launchResult_notInstalled_instanceCheck() {
        LaunchResult result = new LaunchResult.AppNotInstalled("Spotify");
        assertTrue(result instanceof LaunchResult.AppNotInstalled);
    }

    @Test
    public void launchResult_notInstalled_getAppName() {
        LaunchResult.AppNotInstalled result = new LaunchResult.AppNotInstalled("Spotify");
        assertEquals("Spotify", result.getAppName());
    }

    // ── LaunchResult — Error ───────────────────────────────────────

    @Test
    public void launchResult_error_instanceCheck() {
        LaunchResult result = new LaunchResult.Error("Intent not found");
        assertTrue(result instanceof LaunchResult.Error);
    }

    @Test
    public void launchResult_error_getMessage() {
        LaunchResult.Error result = new LaunchResult.Error("Intent not found");
        assertEquals("Intent not found", result.getMessage());
    }

    // ── LaunchResult — Cooldown ────────────────────────────────────

    @Test
    public void launchResult_cooldown_instanceCheck() {
        LaunchResult result = new LaunchResult.Cooldown(1500L);
        assertTrue(result instanceof LaunchResult.Cooldown);
    }

    @Test
    public void launchResult_cooldown_getRemainingMs() {
        LaunchResult.Cooldown result = new LaunchResult.Cooldown(2750L);
        assertEquals(2750L, result.getRemainingMs());
    }

    @Test
    public void launchResult_cooldown_zeroRemaining() {
        LaunchResult.Cooldown result = new LaunchResult.Cooldown(0L);
        assertEquals(0L, result.getRemainingMs());
    }

    // ── LaunchResult — Type exclusivity ───────────────────────────

    @Test
    public void launchResult_success_notInstanceOfOtherTypes() {
        LaunchResult result = new LaunchResult.Success("GITAM");
        assertFalse(result instanceof LaunchResult.AppNotInstalled);
        assertFalse(result instanceof LaunchResult.Error);
        assertFalse(result instanceof LaunchResult.Cooldown);
    }

    // ── AppMapping — shake count constants ─────────────────────────

    @Test
    public void shakeCountConstants_correctValues() {
        assertEquals(2, AppMapping.SHAKE_COUNT_GITAM);
        assertEquals(3, AppMapping.SHAKE_COUNT_WHATSAPP);
        assertEquals(4, AppMapping.SHAKE_COUNT_SPOTIFY);
        assertEquals(5, AppMapping.SHAKE_COUNT_ASSISTANT);
    }

    // ── AssistantSettings Tests ──────────────────────────────────
    @Test
    public void assistantSettings_defaults_areCorrect() {
        com.nova.shaky.model.AssistantSettings settings = com.nova.shaky.model.AssistantSettings.defaults();
        assertTrue(settings.isAssistantEnabled());
        assertEquals(1.0f, settings.getSpeechRate(), 0.001f);
        assertEquals(1.0f, settings.getVoicePitch(), 0.001f);
        assertTrue(settings.isAutoListen());
        assertTrue(settings.isSpeakResponses());
        assertEquals("", settings.getPreferredVoice());
        assertEquals("Local Only", settings.getFutureAiProvider());
    }

    // ── LocalCommandProcessor Tests ──────────────────────────────
    @Test
    public void localCommandProcessor_timeCommand_matchesPattern() {
        com.nova.shaky.commands.LocalCommandProcessor processor = new com.nova.shaky.commands.LocalCommandProcessor();
        com.nova.shaky.commands.CommandResult result = processor.process(null, "what time is it", null);
        assertNotNull(result);
        assertEquals(com.nova.shaky.commands.CommandResult.Type.SUCCESS, result.getType());
        assertTrue(result.getResponseText().startsWith("The time is "));
    }

    @Test
    public void localCommandProcessor_dateCommand_matchesPattern() {
        com.nova.shaky.commands.LocalCommandProcessor processor = new com.nova.shaky.commands.LocalCommandProcessor();
        com.nova.shaky.commands.CommandResult result = processor.process(null, "date", null);
        assertNotNull(result);
        assertEquals(com.nova.shaky.commands.CommandResult.Type.SUCCESS, result.getType());
        assertTrue(result.getResponseText().startsWith("Today's date is "));
    }

    @Test
    public void localCommandProcessor_unrecognizedCommand_returnsNull() {
        com.nova.shaky.commands.LocalCommandProcessor processor = new com.nova.shaky.commands.LocalCommandProcessor();
        com.nova.shaky.commands.CommandResult result = processor.process(null, "tell me a joke", null);
        assertNull(result);
    }
}
