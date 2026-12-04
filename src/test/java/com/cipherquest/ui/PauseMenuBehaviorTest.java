package com.cipherquest.ui;

import com.cipherquest.core.GameEngine;
import com.cipherquest.core.GameSession;
import com.cipherquest.storage.SessionDatabase;
import com.cipherquest.ui.shared.MissionSupportDialog.ExitAction;
import javafx.application.Platform;
import javafx.stage.WindowEvent;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class PauseMenuBehaviorTest {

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
        testDb = new SessionDatabase(tempDir.resolve("pause-test.db"));
        ScreenNavigator.setSession(new GameSession(GameEngine.getInstance(), testDb));
    }

    @AfterEach
    void tearDown() {
        ScreenNavigator.navigateToMainMenu();
        testDb.clearActiveSession();
        ScreenNavigator.setSession(originalSession);
        GameEngine.getInstance().clearListeners();
    }

    @Test
    void windowCloseIsNotInterceptedOnMainMenuOrVictoryScreen() {
        ScreenNavigator.navigateToMainMenu();
        assertFalse(ScreenNavigator.isInGameplay());
        WindowEvent menuClose = new WindowEvent(null, WindowEvent.WINDOW_CLOSE_REQUEST);
        ScreenNavigator.handleWindowCloseRequest(menuClose, w -> ExitAction.EXIT_GAME, () -> {});
        assertFalse(menuClose.isConsumed());

        ScreenNavigator.startExploration();
        assertTrue(ScreenNavigator.isInGameplay());
        ScreenNavigator.navigateToVictoryScreen();
        assertFalse(ScreenNavigator.isInGameplay());
        WindowEvent victoryClose = new WindowEvent(null, WindowEvent.WINDOW_CLOSE_REQUEST);
        ScreenNavigator.handleWindowCloseRequest(victoryClose, w -> ExitAction.EXIT_GAME, () -> {});
        assertFalse(victoryClose.isConsumed());
    }

    @Test
    void windowCloseDuringGameplayConsumesEventAndRoutesAllThreeExitActions() {
        ScreenNavigator.startExploration();
        assertTrue(ScreenNavigator.isInGameplay());

        AtomicBoolean resumed = new AtomicBoolean(false);
        ScreenNavigator.openPauseMenu(() -> resumed.set(true), w -> ExitAction.RESUME, () -> {});
        assertTrue(resumed.get());
        assertTrue(ScreenNavigator.isInGameplay());

        WindowEvent closeToMenu = new WindowEvent(null, WindowEvent.WINDOW_CLOSE_REQUEST);
        ScreenNavigator.handleWindowCloseRequest(closeToMenu, w -> ExitAction.MAIN_MENU, () -> {});
        assertTrue(closeToMenu.isConsumed());
        assertFalse(ScreenNavigator.isInGameplay());
        assertTrue(testDb.hasActiveSession());

        ScreenNavigator.startExploration();
        AtomicInteger exitCount = new AtomicInteger(0);
        WindowEvent closeToExit = new WindowEvent(null, WindowEvent.WINDOW_CLOSE_REQUEST);
        ScreenNavigator.handleWindowCloseRequest(closeToExit, w -> ExitAction.EXIT_GAME, exitCount::incrementAndGet);
        assertTrue(closeToExit.isConsumed());
        assertEquals(1, exitCount.get());
        assertTrue(testDb.hasActiveSession());
    }

    @Test
    void pauseMenuGuardPreventsReentrantDuplicatePrompts() {
        ScreenNavigator.startExploration();
        AtomicInteger promptCalls = new AtomicInteger(0);
        ScreenNavigator.openPauseMenu(null, w -> {
            promptCalls.incrementAndGet();
            ScreenNavigator.openPauseMenu(null, inner -> {
                promptCalls.incrementAndGet();
                return ExitAction.EXIT_GAME;
            }, () -> {});
            return ExitAction.RESUME;
        }, () -> {});
        assertEquals(1, promptCalls.get());
    }

    @Test
    void archiveScreenIncludesMenuButtonForPauseModal() throws Exception {
        javafx.fxml.FXMLLoader loader = new javafx.fxml.FXMLLoader(getClass().getResource("/fxml/archive-screen.fxml"));
        javafx.scene.Parent root = loader.load();
        javafx.scene.control.Button menuButton = (javafx.scene.control.Button) root.lookup("#menuButton");
        assertNotNull(menuButton);
        assertEquals("เมนู", menuButton.getText());
    }
}
