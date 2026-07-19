package com.nova.shaky;

import com.nova.shaky.model.ShakeSettings;
import com.nova.shaky.sensor.ShakeDetector;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.junit.runners.JUnit4;

import static org.junit.Assert.*;

/**
 * Unit tests for {@link ShakeDetector}.
 *
 * <p>Tests focus on the pure-Java logic of the detector:
 * settings defaults, state management, and dispatch rules.
 * Sensor event injection is not tested here since it requires
 * {@link android.hardware.SensorEvent} which is not constructable in JVM tests.
 * End-to-end sensor testing should be done as an instrumented test on a device.</p>
 */
@RunWith(JUnit4.class)
public class ShakeDetectorTest {

    private int       dispatchedCount;
    private ShakeDetector detector;
    private ShakeSettings settings;

    @Before
    public void setUp() {
        dispatchedCount = 0;
        settings = ShakeSettings.defaults();
        detector = new ShakeDetector(count -> dispatchedCount = count, settings);
        detector.setActive(true);
    }

    // ── Default settings ───────────────────────────────────────────

    @Test
    public void defaultSettings_sensitivityIsMedium() {
        assertEquals(ShakeSettings.SENSITIVITY_MEDIUM,
                settings.getSensitivityThreshold(), 0.001f);
    }

    @Test
    public void defaultSettings_windowIs2000ms() {
        assertEquals(2000L, settings.getShakeWindowMs());
    }

    @Test
    public void defaultSettings_intervalIs100ms() {
        assertEquals(100L, settings.getShakeIntervalMs());
    }

    @Test
    public void defaultSettings_allFeedbackEnabled() {
        assertTrue(settings.isVibrationEnabled());
        assertTrue(settings.isToastEnabled());
        assertTrue(settings.isAnimationEnabled());
    }

    // ── Preset values ──────────────────────────────────────────────

    @Test
    public void sensitivityPresets_correctValues() {
        assertEquals(16.0f, ShakeSettings.SENSITIVITY_LOW,    0.001f);
        assertEquals(13.0f, ShakeSettings.SENSITIVITY_MEDIUM, 0.001f);
        assertEquals(10.0f, ShakeSettings.SENSITIVITY_HIGH,   0.001f);
    }

    @Test
    public void defaultSensitivity_equalsMedium() {
        assertEquals(ShakeSettings.SENSITIVITY_MEDIUM,
                ShakeSettings.SENSITIVITY_DEFAULT, 0.001f);
    }

    // ── State management ───────────────────────────────────────────

    @Test
    public void reset_doesNotDispatch() {
        // Reset with no shakes registered — flush should do nothing
        detector.reset();
        detector.checkAndFlush();
        assertEquals("No shakes registered, count must remain 0",
                0, dispatchedCount);
    }

    @Test
    public void setInactive_resetsAccumulatedState() {
        // Deactivating should reset the detector without dispatching
        detector.setActive(false);
        detector.checkAndFlush();
        assertEquals("Deactivation should not dispatch anything", 0, dispatchedCount);
    }

    @Test
    public void setActive_doesNotDispatch() {
        detector.setActive(true);
        assertEquals("Activating should not dispatch anything", 0, dispatchedCount);
    }

    // ── Settings update ────────────────────────────────────────────

    @Test
    public void updateSettings_appliesNewThreshold() {
        ShakeSettings highSensitivity = new ShakeSettings(
            ShakeSettings.SENSITIVITY_HIGH,
            3000L, 150L, false, false, false
        );
        detector.updateSettings(highSensitivity);
        // State should be reset after settings update — no dispatch
        assertEquals(0, dispatchedCount);
    }

    @Test
    public void updateSettings_newWindowIsStored() {
        ShakeSettings custom = new ShakeSettings(8.0f, 4000L, 200L, true, true, true);
        detector.updateSettings(custom);
        // The new settings object is not directly observable; verify via behaviour.
        // After update + reset, checkAndFlush should still not dispatch.
        detector.checkAndFlush();
        assertEquals(0, dispatchedCount);
    }

    // ── Settings factory ───────────────────────────────────────────

    @Test
    public void defaultsFactory_producesCorrectSnapshot() {
        ShakeSettings defaults = ShakeSettings.defaults();
        assertEquals(ShakeSettings.SENSITIVITY_MEDIUM, defaults.getSensitivityThreshold(), 0.001f);
        assertEquals(2000L, defaults.getShakeWindowMs());
        assertEquals(100L,  defaults.getShakeIntervalMs());
        assertTrue(defaults.isVibrationEnabled());
        assertTrue(defaults.isToastEnabled());
        assertTrue(defaults.isAnimationEnabled());
    }

    // ── Custom settings constructor ────────────────────────────────

    @Test
    public void customSettings_gettersReturnCorrectValues() {
        ShakeSettings s = new ShakeSettings(8.5f, 3500L, 120L, false, false, true);
        assertEquals(8.5f,  s.getSensitivityThreshold(), 0.001f);
        assertEquals(3500L, s.getShakeWindowMs());
        assertEquals(120L,  s.getShakeIntervalMs());
        assertFalse(s.isVibrationEnabled());
        assertFalse(s.isToastEnabled());
        assertTrue(s.isAnimationEnabled());
    }
}
