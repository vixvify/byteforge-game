package com.cipherquest.core;

import com.cipherquest.exploration.ArchiveMap;
import com.cipherquest.exploration.ArchiveWalk;
import com.cipherquest.levels.database.DatabaseLevel;
import com.cipherquest.storage.SessionDatabase;
import com.cipherquest.storage.SessionSnapshot;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class GameSessionPersistenceTest {

    @TempDir
    Path tempDir;

    @AfterEach
    void tearDown() {
        GameEngine.getInstance().clearListeners();
    }

    @Test
    void startSaveResumeAndCompleteRunArePersistedAndIdempotent() {
        SessionDatabase db = new SessionDatabase(tempDir.resolve("session.db"));
        GameEngine engine = GameEngine.getInstance();
        GameSession session = new GameSession(engine, db);

        assertFalse(session.hasActiveSession());
        session.start();
        assertTrue(session.hasActiveSession());

        ArchiveWalk walk = new ArchiveWalk(ArchiveMap.load(session.campaign()));
        walk.move(1, 0, 0.05, cp -> cp <= 1);
        session.saveSnapshot(walk);

        GameSession restarted = new GameSession(engine, db);
        SessionSnapshot resumed = restarted.resume().orElseThrow();
        assertEquals(walk.position().x(), resumed.walkX(), 0.0001);
        assertEquals(walk.position().y(), resumed.walkY(), 0.0001);

        restarted.completeCurrentRun(5);
        restarted.completeCurrentRun(5);

        assertFalse(restarted.hasActiveSession());
        assertEquals(1, db.listCompletedRuns().size());
        assertEquals(1, restarted.clearedCampaignCount());
        assertEquals(Set.of(resumed.campaignId()), db.completedCampaignIds());
    }

    @Test
    void completingFinalCheckpointViaSubmitImmediatelyRecordsRunAndClearsActiveSession() {
        SessionDatabase db = new SessionDatabase(tempDir.resolve("victory.db"));
        db.saveActiveSession(new SessionSnapshot(
                "Agent", "original", 600, 1, 7,
                Set.of(1, 2, 3, 4, 5, 6), Set.of(1, 2, 3, 4, 5, 6, 7),
                List.of("clue-1", "clue-2"), false,
                0, 0, false, 15.0, 8.0, ArchiveWalk.Facing.EAST, 30.0,
                Set.of("01-roster"), System.currentTimeMillis()
        ));

        GameEngine engine = GameEngine.getInstance();
        GameSession session = new GameSession(engine, db);
        assertTrue(session.resume().isPresent());

        DatabaseLevel finalLevel = assertInstanceOf(DatabaseLevel.class, engine.getCurrentLevel());
        AnswerResult result = session.submit(finalLevel.getExpectedQuery());

        assertEquals(AnswerResult.Status.GAME_CLEARED, result.getStatus());
        assertFalse(session.hasActiveSession());
        assertEquals(1, db.listCompletedRuns().size());

        // Subsequent VictoryScreenController call must remain idempotent
        session.completeCurrentRun(99);
        assertEquals(1, db.listCompletedRuns().size());
    }
}
