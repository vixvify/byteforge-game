package com.cipherquest.ui.menu;

import com.cipherquest.storage.SessionDatabase.StorageException;
import com.cipherquest.storage.SessionSnapshot;
import com.cipherquest.ui.ScreenNavigator;
import com.cipherquest.ui.shared.GameAudio;
import com.cipherquest.ui.shared.MissionSupportDialog;

import javafx.animation.FadeTransition;
import javafx.animation.Interpolator;
import javafx.animation.ParallelTransition;
import javafx.animation.TranslateTransition;
import javafx.application.Platform;
import javafx.css.PseudoClass;
import javafx.fxml.FXML;
import javafx.scene.canvas.Canvas;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

import java.util.Optional;

public class MainMenuController {
    private static final PseudoClass COMPACT = PseudoClass.getPseudoClass("compact");

    @FXML private StackPane rootPane;
    @FXML private Canvas rainCanvas;
    @FXML private VBox heroCopy;
    @FXML private Region signalSweep;
    @FXML private Region heroArtwork;
    @FXML private Region gateLight;
    @FXML private Button startButton;
    @FXML private Button newGameButton;
    @FXML private Button controlsButton;
    @FXML private Button soundButton;
    @FXML private Label sessionStatusLabel;

    @FXML
    private void initialize() {
        GameAudio.updateButton(soundButton);
        refreshSessionStatus();
        rootPane.widthProperty().addListener((property, before, width) ->
                rootPane.pseudoClassStateChanged(COMPACT, width.doubleValue() < 960));
        rootPane.setOnMouseMoved(event -> {
            if (!Platform.getPreferences().isReducedMotion() && rootPane.getWidth() > 0 && rootPane.getHeight() > 0) {
                heroArtwork.setTranslateX(10 * (0.5 - event.getSceneX() / rootPane.getWidth()));
                heroArtwork.setTranslateY(8 * (0.5 - event.getSceneY() / rootPane.getHeight()));
            }
        });
        rootPane.setOnMouseExited(event -> {
            heroArtwork.setTranslateX(0);
            heroArtwork.setTranslateY(0);
        });

        rainCanvas.widthProperty().bind(rootPane.widthProperty());
        rainCanvas.heightProperty().bind(rootPane.heightProperty());
        MenuRain rain = new MenuRain(rainCanvas);
        ParallelTransition intro = createIntro();
        TranslateTransition signal = new TranslateTransition(Duration.seconds(2.6), signalSweep);
        signal.setFromX(0);
        signal.setToX(156);
        signal.setAutoReverse(true);
        signal.setCycleCount(TranslateTransition.INDEFINITE);
        FadeTransition light = new FadeTransition(Duration.seconds(3.4), gateLight);
        light.setFromValue(0.30);
        light.setToValue(0.85);
        light.setAutoReverse(true);
        light.setCycleCount(FadeTransition.INDEFINITE);
        rootPane.sceneProperty().addListener((property, before, scene) -> {
            if (scene == null) {
                rain.stop();
                intro.stop();
                signal.stop();
                light.stop();
                return;
            }
            rain.start();
            if (!Platform.getPreferences().isReducedMotion()) {
                intro.playFromStart();
                signal.playFromStart();
                light.playFromStart();
            }
        });
    }

    private ParallelTransition createIntro() {
        Duration duration = Duration.millis(460);
        FadeTransition fade = new FadeTransition(duration, heroCopy);
        fade.setFromValue(0.55);
        fade.setToValue(1);
        TranslateTransition slide = new TranslateTransition(duration, heroCopy);
        slide.setFromY(15);
        slide.setToY(0);
        slide.setInterpolator(Interpolator.EASE_OUT);
        return new ParallelTransition(fade, slide);
    }

    private void refreshSessionStatus() {
        var session = ScreenNavigator.session();
        Optional<SessionSnapshot> summary;
        try {
            summary = session.activeSessionSummary();
        } catch (StorageException e) {
            showStorageIssue("อ่านเซฟไม่ได้ · กดเพื่อลองใหม่");
            return;
        }
        if (summary.isPresent()) {
            var snap = summary.get();
            int total = session.campaignProgress().checkpoints().size();
            int displayCheckpoint = snap.currentCheckpoint();
            if (snap.completedCheckpoints().contains(displayCheckpoint)) {
                for (int cp = 1; cp <= total; cp++) {
                    if (!snap.completedCheckpoints().contains(cp)) {
                        displayCheckpoint = cp;
                        break;
                    }
                }
            }
            startButton.setText("เล่นต่อ  →");
            newGameButton.setVisible(true);
            newGameButton.setManaged(true);
            sessionStatusLabel.setText("แคมเปญ " + snap.campaignId()
                    + " · ด่าน " + displayCheckpoint + "/" + total
                    + " · " + snap.score() + " คะแนน");
            sessionStatusLabel.setVisible(true);
            sessionStatusLabel.setManaged(true);
        } else {
            startButton.setText("เข้าสู่โถง  →");
            newGameButton.setVisible(false);
            newGameButton.setManaged(false);
            int cleared = session.clearedCampaignCount();
            if (cleared > 0) {
                sessionStatusLabel.setText("เคลียร์แล้ว " + cleared + " / " + session.totalCampaignCount() + " แคมเปญ");
                sessionStatusLabel.setVisible(true);
                sessionStatusLabel.setManaged(true);
            } else {
                sessionStatusLabel.setVisible(false);
                sessionStatusLabel.setManaged(false);
            }
        }
    }

    @FXML
    private void onStartGame() {
        GameAudio.play(GameAudio.Effect.CONNECT);
        try {
            if (!ScreenNavigator.resumeExploration()) {
                ScreenNavigator.startExploration();
            }
        } catch (StorageException e) {
            showStorageIssue("เปิดหรือบันทึกเซฟไม่ได้ · กดเพื่อลองใหม่");
        }
    }

    private void showStorageIssue(String message) {
        startButton.setText("ลองใหม่");
        newGameButton.setVisible(false);
        newGameButton.setManaged(false);
        sessionStatusLabel.setText(message);
        sessionStatusLabel.setVisible(true);
        sessionStatusLabel.setManaged(true);
    }

    @FXML
    private void onNewGame() {
        GameAudio.play(GameAudio.Effect.CONNECT);
        try {
            if (!ScreenNavigator.session().hasActiveSession() || confirmNewGame()) {
                ScreenNavigator.startExploration();
            }
        } catch (StorageException e) {
            showStorageIssue("เริ่มเกมใหม่ไม่ได้ · เซฟเดิมยังอยู่");
        }
    }

    private boolean confirmNewGame() {
        ButtonType confirmType = new ButtonType("เริ่มใหม่", ButtonBar.ButtonData.OK_DONE);
        ButtonType cancelType = new ButtonType("ยกเลิก", ButtonBar.ButtonData.CANCEL_CLOSE);
        Alert confirm = new Alert(
                Alert.AlertType.CONFIRMATION,
                "ข้อมูลการเล่นที่บันทึกไว้จะถูกล้างและเริ่มแคมเปญใหม่ทันที ต้องการดำเนินการต่อหรือไม่?",
                confirmType,
                cancelType
        );
        confirm.setTitle("เริ่มเกมใหม่");
        confirm.setHeaderText("เริ่มรอบใหม่และล้างความคืบหน้าเดิม?");
        if (newGameButton.getScene() != null) {
            confirm.initOwner(newGameButton.getScene().getWindow());
        }
        var pane = confirm.getDialogPane();
        pane.getStyleClass().add("mission-support");
        var css = MainMenuController.class.getResource("/css/monitor-shared.css");
        if (css != null) {
            pane.getStylesheets().add(css.toExternalForm());
        }
        return confirm.showAndWait().orElse(cancelType) == confirmType;
    }

    @FXML
    private void onToggleSound() {
        GameAudio.toggle(soundButton);
    }

    @FXML
    private void onShowControls() {
        MissionSupportDialog.showControls(controlsButton);
    }
}
