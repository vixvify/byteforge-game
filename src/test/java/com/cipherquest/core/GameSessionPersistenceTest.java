package com.cipherquest.core;

import com.cipherquest.exploration.ArchiveWalk;
import com.cipherquest.levels.database.DatabaseLevel;
import com.cipherquest.storage.SessionDatabase;
import com.cipherquest.storage.SessionSnapshot;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.sql.DriverManager;
import java.sql.SQLException;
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
    void resumeRestoresProgressAndCannotCompleteAnUnfinishedRun() {
        SessionDatabase db = new SessionDatabase(tempDir.resolve("session.db"));
        GameEngine engine = GameEngine.getInstance();
        GameSession session = new GameSession(engine, db);

        assertFalse(session.hasActiveSession());
        ArchiveWalk walk = session.start();
        assertTrue(session.hasActiveSession());

        walk.move(1, 0, 0.05, cp -> cp <= 1);
        session.saveSnapshot(walk);

        GameSession restarted = new GameSession(engine, db);
        SessionSnapshot resumed = restarted.resume().orElseThrow();
        assertEquals(walk.position().x(), resumed.walkX(), 0.0001);
        assertEquals(walk.position().y(), resumed.walkY(), 0.0001);

        assertFalse(restarted.completeCurrentRun(5));
        assertTrue(restarted.hasActiveSession());
        assertTrue(db.listCompletedRuns().isEmpty());
    }

    @Test
    void completingFinalCheckpointViaSubmitImmediatelyRecordsRunAndClearsActiveSession() {
        SessionDatabase db = new SessionDatabase(tempDir.resolve("victory.db"));
        db.saveActiveSession(finalCheckpointSnapshot());

        GameEngine engine = GameEngine.getInstance();
        GameSession session = new GameSession(engine, db);
        assertTrue(session.resume().isPresent());

        DatabaseLevel finalLevel = assertInstanceOf(DatabaseLevel.class, engine.getCurrentLevel());
        AnswerResult result = session.submit(finalLevel.getExpectedQuery());

        assertEquals(AnswerResult.Status.GAME_CLEARED, result.getStatus());
        assertFalse(session.hasActiveSession());
        assertEquals(1, db.listCompletedRuns().size());

        assertTrue(session.completeCurrentRun(99));
        assertEquals(1, db.listCompletedRuns().size());
    }

    @Test
    void failedVictoryWriteKeepsTheSnapshotAndCanBeRetriedOnce() throws SQLException {
        SessionDatabase db = new SessionDatabase(tempDir.resolve("retry-victory.db"));
        SessionSnapshot beforeVictory = finalCheckpointSnapshot();
        db.saveActiveSession(beforeVictory);
        execute(db, """
                CREATE TRIGGER reject_victory BEFORE INSERT ON completed_runs
                BEGIN SELECT RAISE(ABORT, 'test write failure'); END
                """);
        GameEngine engine = GameEngine.getInstance();
        GameSession session = new GameSession(engine, db);
        assertTrue(session.resume().isPresent());
        var finalLevel = assertInstanceOf(DatabaseLevel.class, engine.getCurrentLevel());

        assertEquals(AnswerResult.Status.GAME_CLEARED, session.submit(finalLevel.getExpectedQuery()).getStatus());
        assertEquals(beforeVictory, db.loadActiveSession().orElseThrow());
        assertTrue(db.listCompletedRuns().isEmpty());

        execute(db, "DROP TRIGGER reject_victory");
        assertTrue(session.completeCurrentRun(5));
        assertTrue(session.completeCurrentRun(5));
        assertFalse(session.hasActiveSession());
        assertEquals(1, db.listCompletedRuns().size());
    }

    @Test
    void unreadableSnapshotBlocksStartingOverUntilItCanBeRead() throws SQLException {
        SessionDatabase db = new SessionDatabase(tempDir.resolve("unreadable-session.db"));
        SessionSnapshot saved = finalCheckpointSnapshot();
        db.saveActiveSession(saved);
        GameSession session = new GameSession(GameEngine.getInstance(), db);
        execute(db, "ALTER TABLE active_session RENAME TO preserved_session");

        assertThrows(SessionDatabase.StorageException.class, session::activeSessionSummary);
        assertThrows(SessionDatabase.StorageException.class, session::resume);
        assertThrows(SessionDatabase.StorageException.class, session::start);

        execute(db, "ALTER TABLE preserved_session RENAME TO active_session");
        assertEquals(saved, session.resume().orElseThrow());
    }

    @Test
    void failedNewGameSavePreservesThePreviousSnapshot() throws SQLException {
        SessionDatabase db = new SessionDatabase(tempDir.resolve("failed-new-game.db"));
        SessionSnapshot saved = finalCheckpointSnapshot();
        db.saveActiveSession(saved);
        GameSession session = new GameSession(GameEngine.getInstance(), db);
        execute(db, """
                CREATE TRIGGER reject_restart BEFORE UPDATE ON active_session
                BEGIN SELECT RAISE(ABORT, 'test write failure'); END
                """);

        assertThrows(SessionDatabase.StorageException.class, session::start);
        assertEquals(saved, session.resume().orElseThrow());
    }

    private static void execute(SessionDatabase db, String sql) throws SQLException {
        try (var connection = DriverManager.getConnection("jdbc:sqlite:" + db.dbPath().toAbsolutePath());
             var statement = connection.createStatement()) {
            statement.execute(sql);
        }
    }

    private static SessionSnapshot finalCheckpointSnapshot() {
        return new SessionSnapshot(
                "Agent", "original", 600, 1, 7,
                Set.of(1, 2, 3, 4, 5, 6), Set.of(1, 2, 3, 4, 5, 6, 7),
                List.of("clue-1", "clue-2"), false,
                0, 0, false, 15.0, 8.0, ArchiveWalk.Facing.EAST, 30.0,
                Set.of("01-roster"), System.currentTimeMillis()
        );
    }
}
