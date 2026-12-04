package com.cipherquest.ui.menu;

import com.cipherquest.ui.ScreenNavigator;
import com.cipherquest.ui.shared.ThaiTypography;

import com.cipherquest.core.GameEngine;
import com.cipherquest.core.GameState;
import com.cipherquest.player.Player;
import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TitledPane;
import javafx.util.Duration;

public class VictoryScreenController {

    @FXML private Label endingDescription;
    @FXML private TitledPane endingPanel;
    @FXML private Label scoreLabel;
    @FXML private Label cluesFoundLabel;
    @FXML private Label checkpointsLabel;
    @FXML private Label saveStatus;
    @FXML private Button returnButton;
    private int evidenceCount;

    @FXML
    private void initialize() {
        GameEngine engine = GameEngine.getInstance();
        Player player = engine.getPlayer();

        if (player != null) {
            scoreLabel.setText(String.valueOf(player.getScore()));
            animateScore(player.getScore());
            var walk = ScreenNavigator.archiveWalk();
            evidenceCount = walk == null ? player.getDiscoveredMainClues().size() : walk.collectedEvidenceCount();
            cluesFoundLabel.setText(String.valueOf(evidenceCount));
            checkpointsLabel.setText(player.getCompletedCheckpoints().size() + " / " + engine.getTotalCheckpoints());
            if (engine.getGameState() == GameState.VICTORY) {
                saveCompletedRun();
            }
        }

        boolean hasEnding = engine.isMainEndingUnlocked() && engine.getCurrentLevel() != null;
        endingPanel.setVisible(hasEnding);
        endingPanel.setManaged(hasEnding);
        if (hasEnding) {
            endingDescription.setText(ThaiTypography.withWordBreaks(engine.getCurrentLevel().getEndingMessage()));
        }
    }

    private void animateScore(int score) {
        if (score == 0) {
            return;
        }
        var displayScore = new SimpleIntegerProperty();
        displayScore.addListener((property, before, value) -> scoreLabel.setText(value.toString()));
        Timeline count = new Timeline(new KeyFrame(Duration.millis(860),
                new KeyValue(displayScore, score, Interpolator.EASE_OUT)));
        scoreLabel.sceneProperty().addListener((property, before, scene) -> {
            if (scene == null) {
                count.stop();
                displayScore.set(score);
            } else if (Platform.isFxApplicationThread() && !Platform.getPreferences().isReducedMotion()) {
                displayScore.set(0);
                scoreLabel.setText("0");
                count.playFromStart();
            }
        });
    }

    @FXML
    private void onReturnToMainMenu() {
        if (!saveStatus.isVisible() || saveCompletedRun()) {
            ScreenNavigator.navigateToMainMenu();
        }
    }

    private boolean saveCompletedRun() {
        boolean saved = ScreenNavigator.session().completeCurrentRun(evidenceCount);
        saveStatus.setVisible(!saved);
        saveStatus.setManaged(!saved);
        returnButton.setText(saved ? "กลับหน้าหลัก" : "ลองบันทึกอีกครั้ง");
        return saved;
    }
}
