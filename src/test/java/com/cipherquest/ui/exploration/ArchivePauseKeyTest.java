package com.cipherquest.ui.exploration;

import com.cipherquest.core.GameEngine;
import com.cipherquest.core.GameSession;
import com.cipherquest.exploration.ArchiveWalk;
import com.cipherquest.exploration.FieldActivity;
import com.cipherquest.exploration.FieldNote;
import com.cipherquest.storage.SessionDatabase;
import com.cipherquest.ui.ScreenNavigator;
import com.cipherquest.ui.ScreenNavigatorTestAccess;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class ArchivePauseKeyTest {

    @TempDir
    Path tempDir;

    private GameSession originalSession;
    private SessionDatabase testDb;

    @BeforeAll
    static void initJavaFX() {
        try {
            Platform.startup(() -> {});
        } catch (IllegalStateException ignored) {
        }
    }

    @BeforeEach
    void setUp() {
        originalSession = ScreenNavigator.session();
        testDb = new SessionDatabase(tempDir.resolve("archive-pause-key.db"));
        ScreenNavigatorTestAccess.setSession(new GameSession(GameEngine.getInstance(), testDb));
    }

    @AfterEach
    void tearDown() {
        ScreenNavigator.clearActivePauseHooks();
        ScreenNavigator.navigateToMainMenu();
        testDb.clearActiveSession();
        ScreenNavigatorTestAccess.setSession(originalSession);
        GameEngine.getInstance().clearListeners();
    }

    @Test
    void escapeClosesWorkshopFirstAndOpensPauseMenuOutsideWorkshop() throws Exception {
        ScreenNavigator.startExploration();
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/archive-screen.fxml"));
        loader.load();
        ArchiveController controller = loader.getController();
        ArchiveWalk walk = ScreenNavigator.archiveWalk();
        assertNotNull(walk);

        AtomicInteger pauseCalls = new AtomicInteger(0);
        assertTrue(walk.workshop().isEmpty());
        assertFalse(controller.handleEscapeKey(pauseCalls::incrementAndGet));
        assertEquals(1, pauseCalls.get());

        int workshopCheckpoint = -1;
        FieldNote workshopNote = null;
        for (int cp = 1; cp <= 8; cp++) {
            for (FieldNote note : walk.uncollectedNotes(cp)) {
                if (note.activity() instanceof FieldActivity.Workshop) {
                    workshopCheckpoint = cp;
                    workshopNote = note;
                    break;
                }
            }
            if (workshopNote != null) {
                break;
            }
        }
        assertNotNull(workshopNote, "Expected at least one workshop note in archive map");

        walk.restore(
                workshopNote.position().x(),
                workshopNote.position().y(),
                ArchiveWalk.Facing.SOUTH,
                0,
                Set.of(),
                ignored -> true
        );
        assertTrue(walk.startWorkshop(workshopCheckpoint, workshopNote));
        assertTrue(walk.workshop().isPresent());

        assertTrue(controller.handleEscapeKey(pauseCalls::incrementAndGet));
        assertTrue(walk.workshop().isEmpty());
        assertEquals(1, pauseCalls.get());
    }
}
