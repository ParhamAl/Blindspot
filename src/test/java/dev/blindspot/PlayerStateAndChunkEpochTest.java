package dev.blindspot;

import dev.blindspot.core.model.BlockPos;
import dev.blindspot.core.model.PlayerState;
import dev.blindspot.core.model.RevealCategory;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PlayerStateAndChunkEpochTest {

    @Test
    void chunkUnloadCleansRevealedBlocks() {
        PlayerState state = new PlayerState(UUID.randomUUID(), "Tester");
        state.markChunkSent(2, -3, 1L);
        assertTrue(state.isChunkSent(2, -3));

        long insideChunk = BlockPos.pack(35, 12, -40); // chunk (2, -3)
        long outsideChunk = BlockPos.pack(0, 12, 0);   // chunk (0, 0)
        state.markRevealed(insideChunk, 100L, true);
        state.markRevealed(outsideChunk, 100L, false);

        state.markChunkUnloaded(2, -3);
        assertFalse(state.isChunkSent(2, -3));
        assertNull(state.getChunkEpoch(2, -3));
        assertFalse(state.isRevealed(insideChunk));
        assertTrue(state.isRevealed(outsideChunk));
    }

    @Test
    void revealCategoryAllOverridesIndividual() {
        PlayerState state = new PlayerState(UUID.randomUUID(), "Admin");
        assertFalse(state.isCategoryRevealed(RevealCategory.ORES));
        state.setCategoryRevealed(RevealCategory.ALL, true);
        assertTrue(state.isCategoryRevealed(RevealCategory.ORES));
        assertTrue(state.isCategoryRevealed(RevealCategory.FREECAM));
        assertEquals(RevealCategory.STRUCTURES, RevealCategory.parse("dungeons"));
    }

    @Test
    void spawnBudgetResetsAfterWindow() {
        PlayerState state = new PlayerState(UUID.randomUUID(), "Player");
        assertTrue(state.consumeSpawnCheckBudget(2, 1000L));
        assertTrue(state.consumeSpawnCheckBudget(2, 1010L));
        assertFalse(state.consumeSpawnCheckBudget(2, 1020L));
        assertTrue(state.consumeSpawnCheckBudget(2, 1060L));
    }

    @Test
    void gameModeFlagsUpdateImmediately() {
        PlayerState state = new PlayerState(UUID.randomUUID(), "Switcher");
        assertFalse(state.isInCreative());
        assertFalse(state.isInSpectator());

        state.setGameModeFlags(false, true);
        assertFalse(state.isInCreative());
        assertTrue(state.isInSpectator());

        state.setGameModeFlags(true, false);
        assertTrue(state.isInCreative());
        assertFalse(state.isInSpectator());
    }
}
