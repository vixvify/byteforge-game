package com.cipherquest.storage;

import com.cipherquest.exploration.ArchiveWalk;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class SessionDatabaseTest {

    @TempDir
    Path tempDir;

    @Test
    void roundTripsSingleActiveSessionAndOverwritesOnSubsequentSave() {
        SessionDatabase db = new SessionDatabase(tempDir.resolve("nested/byteforge.db"));
        assertFalse(db.hasActiveSession());
        assertTrue(db.loadActiveSession().isEmpty());

        SessionSnapshot first = new SessionSnapshot(
                "Agent", "solar", 250, 1, 3,
                Set.of(1, 2), Set.of(1, 2, 3), List.of("clue-1", "clue-2"), false,
                2, 1, true, 12.5, 8.75, ArchiveWalk.Facing.EAST, 42.25,
                Set.of("01-note", "02-procedure"), 1700000000000L
        );
        db.saveActiveSession(first);

        assertTrue(db.hasActiveSession());
        SessionSnapshot loaded = db.loadActiveSession().orElseThrow();
        assertEquals("solar", loaded.campaignId());
        assertEquals(250, loaded.score());
        assertEquals(3, loaded.currentCheckpoint());
        assertEquals(Set.of(1, 2), loaded.completedCheckpoints());
        assertEquals(Set.of(1, 2, 3), loaded.unlockedCheckpoints());
        assertEquals(List.of("clue-1", "clue-2"), loaded.discoveredClueIds());
        assertEquals(2, loaded.levelAttempts());
        assertEquals(1, loaded.levelHintLevel());
        assertTrue(loaded.levelHintUsed());
        assertEquals(12.5, loaded.walkX(), 0.0001);
        assertEquals(8.75, loaded.walkY(), 0.0001);
        assertEquals(ArchiveWalk.Facing.EAST, loaded.walkFacing());
        assertEquals(42.25, loaded.walkDistance(), 0.0001);
        assertEquals(Set.of("01-note", "02-procedure"), loaded.collectedNoteIds());

        SessionSnapshot updated = new SessionSnapshot(
                "Agent", "solar", 400, 1, 4,
                Set.of(1, 2, 3), Set.of(1, 2, 3, 4), List.of("clue-1", "clue-2", "clue-3"), false,
                0, 0, false, 15.0, 9.0, ArchiveWalk.Facing.NORTH, 60.0,
                Set.of("01-note", "02-procedure", "03-signal"), 1700000100000L
        );
        db.saveActiveSession(updated);
        SessionSnapshot reloaded = db.loadActiveSession().orElseThrow();
        assertEquals(400, reloaded.score());
        assertEquals(4, reloaded.currentCheckpoint());
        assertEquals(ArchiveWalk.Facing.NORTH, reloaded.walkFacing());

        db.clearActiveSession();
        assertFalse(db.hasActiveSession());
        assertTrue(db.loadActiveSession().isEmpty());
    }

    @Test
    void recordsAndListsCompletedRunsAndDistinctCampaigns() {
        SessionDatabase db = new SessionDatabase(tempDir.resolve("byteforge.db"));
        db.recordCompletedRun(new CompletedRun(0, "original", "Agent", 700, 0, 14, 1000L));
        db.recordCompletedRun(new CompletedRun(0, "solar", "Agent", 650, 2, 12, 2000L));
        db.recordCompletedRun(new CompletedRun(0, "original", "Agent", 720, 0, 14, 3000L));

        List<CompletedRun> runs = db.listCompletedRuns();
        assertEquals(3, runs.size());
        assertEquals("original", runs.getFirst().campaignId());
        assertEquals(720, runs.getFirst().score());
        assertEquals(Set.of("original", "solar"), db.completedCampaignIds());
    }

    @Test
    void corruptedDatabaseIsReportedAsUnreadableInsteadOfMissing() throws Exception {
        Path dbPath = tempDir.resolve("corrupted.db");
        Files.writeString(dbPath, "not-a-valid-sqlite-database");

        SessionDatabase db = new SessionDatabase(dbPath);
        assertThrows(SessionDatabase.StorageException.class, db::hasActiveSession);
        assertThrows(SessionDatabase.StorageException.class, db::loadActiveSession);
        assertTrue(db.listCompletedRuns().isEmpty());
        assertTrue(db.completedCampaignIds().isEmpty());
    }
}
