package com.cipherquest.core;

import com.cipherquest.campaign.CampaignSet;
import com.cipherquest.exploration.ArchiveWalk;
import com.cipherquest.storage.SessionSnapshot;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

class SessionRestoreTest {

    @AfterEach
    void tearDown() {
        GameEngine.getInstance().clearListeners();
    }

    @Test
    void restoresEngineAndLevelProgressAndClampsInvalidCheckpoint() {
        GameEngine engine = GameEngine.getInstance();
        SessionSnapshot snapshot = new SessionSnapshot(
                "Agent", "lunar", 320, 2, 99,
                Set.of(1, 2), Set.of(1), List.of("clue-1"), false,
                4, 2, true, 5.5, 8.5, ArchiveWalk.Facing.NORTH, 12.0,
                Set.of("01-roster"), System.currentTimeMillis()
        );

        engine.restoreFromSnapshot(snapshot);

        assertEquals(CampaignSet.fromId("lunar"), engine.getCampaign());
        assertEquals(320, engine.getPlayer().getScore());
        assertEquals(2, engine.getPlayer().getHintsUsed());
        assertTrue(engine.isCheckpointUnlocked(3));
        assertTrue(engine.getCurrentCheckpoint() >= 1 && engine.getCurrentCheckpoint() <= engine.getTotalCheckpoints());
        assertTrue(engine.isCheckpointUnlocked(engine.getCurrentCheckpoint()));
        assertEquals(4, engine.getCurrentLevel().getAttempts());
        assertEquals(2, engine.getCurrentLevel().getHintLevel());
        assertTrue(engine.getCurrentLevel().hasUsedHint());
        assertEquals(GameState.PLAYING, engine.getGameState());
    }

    @Test
    void campaignRandomExcludingPrefersUnplayedAndFallsBackWhenAllCleared() {
        Set<String> allIds = CampaignSet.all().stream().map(CampaignSet::id).collect(Collectors.toSet());
        String onlyRemaining = allIds.iterator().next();
        Set<String> excluded = allIds.stream().filter(id -> !id.equals(onlyRemaining)).collect(Collectors.toSet());

        assertEquals(onlyRemaining, CampaignSet.randomExcluding(excluded).id());
        assertNotNull(CampaignSet.randomExcluding(allIds));
    }
}
