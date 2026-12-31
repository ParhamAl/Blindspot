package dev.blindspot;

import dev.blindspot.config.BlindspotConfig;
import dev.blindspot.core.model.PlayerState;
import dev.blindspot.detection.SuspicionTracker;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AlertAndDetectionTest {

    @Test
    void undergroundModeHysteresisPreventsFlicker() {
        // Starts on surface -> descending below hideLevel (52) switches ON
        assertFalse(PlayerState.computeNextUndergroundMode(false, 52.5, 52, 8));
        assertTrue(PlayerState.computeNextUndergroundMode(false, 51.9, 52, 8));

        // While underground, stays ON until eyeY >= hideLevel + hysteresis (60)
        assertTrue(PlayerState.computeNextUndergroundMode(true, 52.0, 52, 8));
        assertTrue(PlayerState.computeNextUndergroundMode(true, 59.9, 52, 8));
        assertFalse(PlayerState.computeNextUndergroundMode(true, 60.0, 52, 8));
    }

    @Test
    void hiddenDigStreakRequiresTwoConfirmationsWithinWindow() {
        PlayerState state = new PlayerState(UUID.randomUUID(), "Miner");
        assertEquals(1, state.recordHiddenDigHit(1000L, 60_000L));
        assertEquals(2, state.recordHiddenDigHit(5000L, 60_000L));
        // After window expires, resets back to 1
        assertEquals(1, state.recordHiddenDigHit(70_000L, 60_000L));
    }

    @Test
    void alertCooldownPreventsChatSpam() {
        SuspicionTracker tracker = new SuspicionTracker();
        BlindspotConfig cfg = BlindspotConfig.fromMemory(
                new YamlConfiguration(), new YamlConfiguration(),
                new YamlConfiguration(), new YamlConfiguration(), new YamlConfiguration());

        AtomicInteger alerts = new AtomicInteger(0);
        tracker.setViolationListener((rec, total, lvl, c) -> alerts.incrementAndGet());

        UUID pid = UUID.randomUUID();
        tracker.recordFlag(pid, "Tester", "world", 0, 20, 0, "xray-hidden-dig", "test 1", 35.0, cfg);
        tracker.recordFlag(pid, "Tester", "world", 1, 20, 0, "xray-hidden-dig", "test 2", 35.0, cfg);
        assertEquals(1, alerts.get(), "Duplicate alerts for same check within 10s must be suppressed");

        // Different check notifies immediately
        tracker.recordFlag(pid, "Tester", "world", 1, 20, 0, "freecam-interact", "test 3", 35.0, cfg);
        assertEquals(2, alerts.get(), "Distinct check category must notify immediately");
    }

    @Test
    void checkCategoryClassifiesXrayFreecamEspClient() {
        assertEquals("Freecam", SuspicionTracker.classifyCategory("freecam-interact"));
        assertEquals("Freecam", SuspicionTracker.classifyCategory("freecam-dig"));
        assertEquals("Freecam", SuspicionTracker.classifyCategory("impossible-reach"));
        assertEquals("ESP", SuspicionTracker.classifyCategory("esp-interact"));
        assertEquals("Client", SuspicionTracker.classifyCategory("client-brand"));
        assertEquals("Client", SuspicionTracker.classifyCategory("client-mod"));
        assertEquals("X-Ray", SuspicionTracker.classifyCategory("xray-hidden-dig"));
        assertEquals("X-Ray", SuspicionTracker.classifyCategory("ore-rate"));
    }

    @Test
    void exemptionsBlockSpectatorCreativeFlyingAndGraceWindows() {
        long now = 100_000L;
        PlayerState clean = new PlayerState(UUID.randomUUID(), "SurvivalPlayer");
        assertFalse(BlindspotPlugin.isExemptFromAlertsCore(clean, false, now));
        assertTrue(BlindspotPlugin.isExemptFromAlertsCore(clean, true, now));

        PlayerState spectator = new PlayerState(UUID.randomUUID(), "Spec");
        spectator.setGameModeFlags(false, true);
        assertTrue(BlindspotPlugin.isExemptFromAlertsCore(spectator, false, now));

        PlayerState creative = new PlayerState(UUID.randomUUID(), "Crea");
        creative.setGameModeFlags(true, false);
        assertTrue(BlindspotPlugin.isExemptFromAlertsCore(creative, false, now));

        PlayerState flying = new PlayerState(UUID.randomUUID(), "Flyer");
        flying.setFlying(true);
        assertTrue(BlindspotPlugin.isExemptFromAlertsCore(flying, false, now));

        PlayerState gmGrace = new PlayerState(UUID.randomUUID(), "GmSwitch");
        gmGrace.setLastGameModeChangeMs(now - 2000L);
        assertTrue(BlindspotPlugin.isExemptFromAlertsCore(gmGrace, false, now));
        assertFalse(BlindspotPlugin.isExemptFromAlertsCore(gmGrace, false, now + 4000L));

        PlayerState tpGrace = new PlayerState(UUID.randomUUID(), "Teleporter");
        tpGrace.setLastTeleportMs(now - 1000L);
        assertTrue(BlindspotPlugin.isExemptFromAlertsCore(tpGrace, false, now));
        assertFalse(BlindspotPlugin.isExemptFromAlertsCore(tpGrace, false, now + 3000L));
    }
}
