package com.cipherquest.core;

import com.cipherquest.exploration.ArchiveMap;
import com.cipherquest.exploration.ArchiveWalk;
import com.cipherquest.storage.SessionDatabase;
import com.cipherquest.storage.SessionSnapshot;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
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
}
