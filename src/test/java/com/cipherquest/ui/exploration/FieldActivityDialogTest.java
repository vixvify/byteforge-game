package com.cipherquest.ui.exploration;

import com.cipherquest.exploration.FieldActivity;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class FieldActivityDialogTest {

    @BeforeAll
    static void initJavaFX() {
        try {
            Platform.startup(() -> {});
        } catch (IllegalStateException ignored) {
        }
    }

    @Test
    void dialPanelPreservesFeedbackAcrossTumblerClicksAndSolvesOnValidCode() throws Exception {
        FutureTask<Void> check = new FutureTask<>(() -> {
            var lock = new FieldActivity.DialLock("หมุนรหัส 4 หลัก", List.of(9, 1, 0, 2));
            Button confirm = new Button();
            Label feedback = new Label();
            AtomicReference<FieldActivity.Attempt> submitted = new AtomicReference<>();

            VBox panel = FieldActivityDialog.dialPanel(lock, confirm, null, attempt -> {
                submitted.set(attempt);
                return lock.solvedBy(attempt);
            }, feedback);
            VBox root = new VBox(panel, confirm, feedback);
            Scene scene = new Scene(root, 600, 400);
            root.applyCss();
            root.layout();

            Button down0 = (Button) scene.lookup("#dialDown0");
            Button up1 = (Button) scene.lookup("#dialUp1");
            Button up3 = (Button) scene.lookup("#dialUp3");
            Label value0 = (Label) scene.lookup("#dialValue0");
            Label state = (Label) scene.lookup("#dialState");

            assertNotNull(down0.getAccessibleText());
            assertFalse(down0.getAccessibleText().isBlank());

            down0.fire();
            assertEquals("9", value0.getText());

            confirm.fire();
            assertTrue(state.getText().contains("9000"), state.getText());
            assertTrue(state.getText().contains("2/4"), state.getText());

            up1.fire();
            assertTrue(state.getText().contains("9000"), "Dial adjustment should keep last attempt feedback");
            assertEquals("", feedback.getText());

            up3.fire();
            up3.fire();
            confirm.fire();
            assertEquals(new FieldActivity.Attempt.Code(List.of(9, 1, 0, 2)), submitted.get());
            assertTrue(lock.solvedBy(submitted.get()));
            return null;
        });
        Platform.runLater(check);
        check.get(10, TimeUnit.SECONDS);
    }
}
