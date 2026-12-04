package com.cipherquest.ui;

import com.cipherquest.ui.shared.GameAudio;
import com.cipherquest.ui.shared.MissionSupportDialog;
import com.cipherquest.ui.shared.ScreenMotion;

import com.cipherquest.core.GameEngine;
import com.cipherquest.core.AnswerResult;
import com.cipherquest.core.GameSession;
import com.cipherquest.exploration.ArchiveMap;
import com.cipherquest.exploration.ArchiveWalk;
import javafx.animation.PauseTransition;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;
import javafx.stage.Window;
import javafx.stage.WindowEvent;
import javafx.util.Duration;

import java.io.IOException;
import java.util.Objects;
import java.util.function.Function;

public class ScreenNavigator {

    private static GameSession session = new GameSession(GameEngine.getInstance());
    private static Stage primaryStage;
    private static ArchiveWalk archiveWalk;
    private static int archiveArrival;
    private static boolean victoryScreenActive;
    private static boolean pauseMenuOpen;
    private static Runnable activePauseHook;
    private static Runnable activeResumeHook;

    public static GameSession session() {
        return session;
    }

    static void setSession(GameSession customSession) {
        session = Objects.requireNonNull(customSession, "session cannot be null");
    }

    public static void setPrimaryStage(Stage stage) {
        primaryStage = stage;
    }

    public static void startAudio() {
        GameAudio.start();
    }

    public static void stopAudio() {
        GameAudio.shutdown();
    }

    public static Stage getPrimaryStage() {
        return primaryStage;
    }

    public static boolean isInGameplay() {
        return archiveWalk != null && !victoryScreenActive;
    }

    public static void setActivePauseHooks(Runnable onPause, Runnable onResume) {
        activePauseHook = onPause;
        activeResumeHook = onResume;
    }

    public static void clearActivePauseHooks() {
        activePauseHook = null;
        activeResumeHook = null;
    }

    public static void openPauseMenu(Runnable onResume) {
        openPauseMenu(onResume, MissionSupportDialog::showPauseMenu, Platform::exit);
    }

    static void openPauseMenu(
            Runnable onResume,
            Function<Window, MissionSupportDialog.ExitAction> prompt,
            Runnable exitAction
    ) {
        if (pauseMenuOpen || !isInGameplay()) {
            return;
        }
        pauseMenuOpen = true;
        if (activePauseHook != null) {
            activePauseHook.run();
        }
        MissionSupportDialog.ExitAction choice;
        try {
            choice = prompt.apply(primaryStage);
        } finally {
            pauseMenuOpen = false;
        }
        switch (choice == null ? MissionSupportDialog.ExitAction.RESUME : choice) {
            case MAIN_MENU -> {
                saveCurrentSnapshot();
                navigateToMainMenu();
            }
            case EXIT_GAME -> {
                saveCurrentSnapshot();
                exitAction.run();
            }
            case RESUME -> {
                Runnable resumeCallback = onResume != null ? onResume : activeResumeHook;
                if (resumeCallback != null) {
                    resumeCallback.run();
                }
            }
        }
    }

    public static void handleWindowCloseRequest(WindowEvent event) {
        handleWindowCloseRequest(event, MissionSupportDialog::showPauseMenu, Platform::exit);
    }

    static void handleWindowCloseRequest(
            WindowEvent event,
            Function<Window, MissionSupportDialog.ExitAction> prompt,
            Runnable exitAction
    ) {
        if (!isInGameplay()) {
            return;
        }
        event.consume();
        openPauseMenu(null, prompt, exitAction);
    }

    public static void navigateToMainMenu() {
        if (archiveWalk != null) {
            saveCurrentSnapshot();
        }
        clearActivePauseHooks();
        archiveWalk = null;
        archiveArrival = 0;
        victoryScreenActive = false;
        loadScene("/fxml/main-menu.fxml", "/css/main-menu.css", "Byteforge - Main Menu");
    }

    public static void startExploration() {
        archiveWalk = session.start();
        archiveArrival = 0;
        victoryScreenActive = false;
        showArchive();
    }

    public static boolean resumeExploration() {
        var resumed = session.resume();
        if (resumed.isEmpty()) {
            return false;
        }
        var snapshot = resumed.get();
        var progress = session.campaignProgress();
        ArchiveWalk walk = new ArchiveWalk(ArchiveMap.load(session.campaign()));
        walk.restore(
                snapshot.walkX(),
                snapshot.walkY(),
                snapshot.walkFacing(),
                snapshot.walkDistance(),
                snapshot.collectedNoteIds(),
                checkpoint -> progress.status(checkpoint) != GameSession.CheckpointStatus.LOCKED
        );
        archiveWalk = walk;
        archiveArrival = 0;
        victoryScreenActive = false;
        showArchive();
        return true;
    }

    public static void saveCurrentSnapshot() {
        if (archiveWalk != null) {
            session.saveSnapshot(archiveWalk);
        }
    }

    public static ArchiveWalk archiveWalk() {
        return archiveWalk;
    }

    public static int takeArchiveArrival() {
        int checkpoint = archiveArrival;
        archiveArrival = 0;
        return checkpoint;
    }

    public static void navigateToArchive() {
        if (archiveWalk == null) {
            navigateToMainMenu();
            return;
        }
        victoryScreenActive = false;
        saveCurrentSnapshot();
        showArchive();
    }

    private static void showArchive() {
        loadScene("/fxml/archive-screen.fxml", new String[]{"/css/monitor-shared.css", "/css/archive-screen.css"},
                "Byteforge — Archive");
    }

    public static void navigateToCurrentLevel() {
        victoryScreenActive = false;
        saveCurrentSnapshot();
        session.currentMission().ifPresentOrElse(ScreenNavigator::showMission, ScreenNavigator::navigateToMainMenu);
    }

    private static void showMission(GameSession.Mission mission) {
        String title = "Byteforge — " + mission.title();
        switch (mission.screenType()) {
            case PASSKEY -> loadScene(
                    "/fxml/passkey-screen.fxml",
                    new String[]{"/css/monitor-shared.css", "/css/passkey-screen.css"},
                    title
            );
            case TERMINAL -> loadScene(
                    "/fxml/terminal-screen.fxml",
                    new String[]{"/css/monitor-shared.css", "/css/terminal-screen.css"},
                    title
            );
            case SQL_WORKBENCH -> loadScene(
                    "/fxml/sql-workbench-screen.fxml",
                    new String[]{"/css/monitor-shared.css", "/css/sql-workbench-screen.css"},
                    title
            );
        }
    }

    public static String checkpointText(GameSession.Mission mission) {
        return "CHECKPOINT " + mission.checkpoint() + " / " + mission.total();
    }

    public static void navigateToVictoryScreen() {
        victoryScreenActive = true;
        loadScene(
                "/fxml/victory-screen.fxml",
                new String[]{"/css/monitor-shared.css", "/css/victory-screen.css"},
                "Byteforge — Mission Accomplished"
        );
    }

    public static void continueAfterFeedback(Node screenControl, AnswerResult answer, Duration delay) {
        PauseTransition pause = new PauseTransition(delay);
        pause.setOnFinished(event -> {
            if (screenControl.getScene() == null) {
                return;
            }
            if (answer.getStatus() == AnswerResult.Status.GAME_CLEARED) {
                navigateToVictoryScreen();
                return;
            }
            int clearedCheckpoint = session.currentMission().map(GameSession.Mission::checkpoint).orElse(0);
            if (!session.advance()) {
                return;
            }
            if (archiveWalk == null) {
                navigateToCurrentLevel();
            } else {
                archiveArrival = clearedCheckpoint;
                navigateToArchive();
            }
        });
        pause.play();
    }

    private static void loadScene(String fxmlPath, String cssPath, String title) {
        loadScene(fxmlPath, new String[]{cssPath}, title);
    }

    private static void loadScene(String fxmlPath, String[] cssPaths, String title) {
        if (primaryStage == null) {
            return;
        }

        try {
            FXMLLoader loader = new FXMLLoader(ScreenNavigator.class.getResource(fxmlPath));
            Parent root = loader.load();

            Scene scene = primaryStage.getScene();
            if (scene == null) {
                scene = new Scene(root, 1280, 720);
                primaryStage.setScene(scene);
            } else {
                scene.setRoot(root);
            }

            scene.getStylesheets().clear();
            for (String css : cssPaths) {
                var resource = ScreenNavigator.class.getResource(css);
                if (resource != null) {
                    scene.getStylesheets().add(resource.toExternalForm());
                }
            }

            primaryStage.setTitle(title);
            if (!root.getStyleClass().contains("main-root")) {
                ScreenMotion.reveal(root, 7, 0.65, 240);
            }
        } catch (IOException error) {
            throw new IllegalStateException("Could not open screen " + fxmlPath, error);
        }
    }
}
