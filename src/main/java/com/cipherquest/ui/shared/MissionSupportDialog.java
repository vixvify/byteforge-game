package com.cipherquest.ui.shared;

import com.cipherquest.core.GameSession;
import com.cipherquest.exploration.FieldNote;
import com.cipherquest.knowledge.SqlTopic;
import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.VBox;
import javafx.stage.Window;

import java.util.List;
import java.util.function.Function;

public final class MissionSupportDialog {
    public enum ExitAction {
        RESUME,
        MAIN_MENU,
        EXIT_GAME
    }

    private MissionSupportDialog() {}

    public static ExitAction showPauseMenu(Window owner) {
        return createPauseMenuDialog(owner).showAndWait().orElse(ExitAction.RESUME);
    }

    public static Dialog<ExitAction> createPauseMenuDialog(Window owner) {
        Dialog<ExitAction> dialog = new Dialog<>();
        if (owner != null) {
            dialog.initOwner(owner);
        }
        dialog.setTitle("หยุดเกมชั่วคราว");
        var pane = dialog.getDialogPane();
        pane.getStyleClass().add("mission-support");
        var css = MissionSupportDialog.class.getResource("/css/monitor-shared.css");
        if (css != null) {
            pane.getStylesheets().add(css.toExternalForm());
        }
        pane.setPrefWidth(450);

        VBox header = new VBox(6,
                label("หยุดเกมชั่วคราว", "support-title"),
                paragraph("ความคืบหน้าและตำแหน่งของคุณถูกบันทึกอัตโนมัติแล้ว"));
        pane.setHeader(header);
        pane.setContent(new VBox(8, paragraph("เลือกกลับไปเล่นต่อ กลับหน้าหลัก หรือออกจากเกม")));

        ButtonType resumeButton = new ButtonType("เล่นต่อ", ButtonBar.ButtonData.CANCEL_CLOSE);
        ButtonType mainMenuButton = new ButtonType("กลับหน้าหลัก", ButtonBar.ButtonData.OTHER);
        ButtonType exitButton = new ButtonType("ออกจากเกม", ButtonBar.ButtonData.OTHER);
        pane.getButtonTypes().addAll(resumeButton, mainMenuButton, exitButton);

        if (pane.lookupButton(resumeButton) instanceof Button resumeBtn) {
            resumeBtn.setDefaultButton(true);
        }
        if (pane.lookupButton(exitButton) instanceof Button exitBtn) {
            exitBtn.setDefaultButton(false);
        }

        dialog.setResultConverter(button -> {
            if (button == mainMenuButton) {
                return ExitAction.MAIN_MENU;
            }
            if (button == exitButton) {
                return ExitAction.EXIT_GAME;
            }
            return ExitAction.RESUME;
        });
        return dialog;
    }

    public static void showControls(Node owner) {
        Dialog<Void> dialog = createDialog(owner, "วิธีเล่น", "สำรวจโถงเพื่อเก็บข้อมูลสำคัญก่อนเปิดภารกิจหลัก");
        dialog.getDialogPane().setContent(new VBox(12,
                section("WASD หรือปุ่มลูกศร", "1) อ่านเอกสารสีทองให้ครบ 2) ทำภารกิจที่จุดสีฟ้าเพื่อเก็บหลักฐาน 3) เปิดสถานีสีเขียวเพื่อทำภารกิจหลัก", "support-copy"),
                section("E", "อ่านเอกสารสีทอง เปิดจุดสีฟ้า หรือเปิดสถานีสีเขียวเมื่อเดินเข้าใกล้", "support-copy"),
                section("Esc", "กลับโถงสำรวจจากหน้าภารกิจหลัก", "support-copy")));
        dialog.show();
    }

    public static void showHints(Node owner, GameSession session) {
        Dialog<Void> dialog = createDialog(owner, "คำใบ้ภารกิจ",
                "เปิดทีละขั้นเมื่อคิดต่อไม่ออก การเปิดคำใบ้มีผลต่อคะแนนด่าน");
        VBox history = new VBox(10);
        Button reveal = new Button();
        reveal.setId("revealHintButton");
        reveal.getStyleClass().add("primary-button");
        ScrollPane scroll = scrollable(history);
        scroll.setPrefViewportHeight(170);
        setHintProgress(history, reveal, session.hintProgress());
        reveal.setOnAction(event -> {
            setHintProgress(history, reveal, session.revealHint());
            Platform.runLater(() -> scroll.setVvalue(1));
        });
        dialog.getDialogPane().setContent(new VBox(12, scroll, reveal));
        dialog.show();
    }

    public static void showKnowledge(Node owner, List<SqlTopic> topics) {
        Dialog<Void> dialog = createDialog(owner, "ความรู้ SQL สำหรับด่านนี้",
                "เปิดอ่านระหว่างเขียน Query ได้โดยไม่เสียคะแนน ตัวอย่างใช้ตารางสมมติ");
        chooseEntry(dialog, topics, 0, SqlTopic::getTitle, topic -> new VBox(10,
                paragraph(topic.getConceptOverview()),
                section("รูปแบบคำสั่ง", topic.getSyntax(), "support-code"),
                paragraph(topic.getExplanation()),
                section("ตัวอย่าง", topic.getExampleQuery(), "support-code"),
                section("ผลลัพธ์ที่คาดไว้", topic.getExpectedResult(), "support-copy"),
                section("จุดที่มักพลาด", topic.getCommonMistakes(), "support-copy")));
        dialog.show();
    }

    public static void showFieldNotes(Node owner, List<FieldNote> notes) {
        showFieldNotes(owner, notes, () -> {});
    }

    public static void showFieldNotes(Node owner, List<FieldNote> notes, Runnable onClose) {
        Dialog<Void> dialog = createDialog(owner, "สมุดภาคสนาม",
                "เอกสารที่อ่านและเบาะแสที่กู้ได้ของสถานีนี้");
        if (!notes.isEmpty()) {
            VBox entries = new VBox(12);
            for (FieldNote note : notes) {
                entries.getChildren().add(fieldNoteEntry(note));
            }
            dialog.getDialogPane().setContent(scrollable(entries));
        } else {
            dialog.getDialogPane().setContent(paragraph("ยังไม่มีข้อมูล · ลองเปิดเอกสารสีทองในโถง"));
        }
        dialog.setOnHidden(event -> onClose.run());
        dialog.show();
    }

    public static Node fieldNoteEntry(FieldNote note) {
        VBox entry = section(note.title(), note.text(), "support-copy");
        if (!note.usage().isBlank()) {
            entry.getChildren().add(label("ใช้กับ  " + note.usage(), "field-note-use"));
        }
        return entry;
    }

    private static void setHintProgress(VBox history, Button reveal, GameSession.HintProgress progress) {
        history.getChildren().clear();
        List<String> revealed = progress.revealed();
        if (revealed.isEmpty()) {
            history.getChildren().add(paragraph("ยังไม่ได้เปิดคำใบ้"));
        }
        for (int index = 0; index < revealed.size(); index++) {
            history.getChildren().add(section("คำใบ้ " + (index + 1), revealed.get(index), "support-copy"));
        }
        reveal.setDisable(!progress.canReveal());
        reveal.setText(progress.canReveal()
                ? "เปิดคำใบ้ " + (revealed.size() + 1) + " / " + progress.total()
                : "เปิดคำใบ้ครบแล้ว");
    }

    private static <T> void chooseEntry(Dialog<Void> dialog, List<T> entries, int initialIndex,
                                        Function<T, String> title, Function<T, Node> content) {
        if (entries.isEmpty()) {
            dialog.getDialogPane().setContent(paragraph("ยังไม่มีข้อมูลสำหรับด่านนี้"));
            return;
        }
        ComboBox<String> picker = new ComboBox<>();
        picker.getItems().setAll(entries.stream().map(title).toList());
        picker.setMaxWidth(Double.MAX_VALUE);
        picker.setAccessibleText("เลือกหัวข้อ");
        VBox details = new VBox();
        ScrollPane scroll = scrollable(details);
        picker.getSelectionModel().selectedIndexProperty().addListener((property, previous, selected) -> {
            if (selected.intValue() >= 0) {
                details.getChildren().setAll(content.apply(entries.get(selected.intValue())));
                scroll.setVvalue(0);
            }
        });
        picker.getSelectionModel().select(initialIndex);
        dialog.getDialogPane().setContent(new VBox(12, picker, scroll));
    }

    public static Dialog<Void> createDialog(Node owner, String title, String instructions) {
        Dialog<Void> dialog = new Dialog<>();
        dialog.initOwner(owner.getScene().getWindow());
        dialog.setTitle(title);
        var pane = dialog.getDialogPane();
        pane.getStyleClass().add("mission-support");
        pane.getStylesheets().add(MissionSupportDialog.class.getResource("/css/monitor-shared.css").toExternalForm());
        pane.setPrefWidth(520);
        VBox header = new VBox(6, label(title, "support-title"));
        if (!instructions.isBlank()) {
            header.getChildren().add(paragraph(instructions));
        }
        pane.setHeader(header);
        pane.getButtonTypes().add(new ButtonType("ปิด", ButtonBar.ButtonData.CANCEL_CLOSE));
        return dialog;
    }

    private static ScrollPane scrollable(Node content) {
        content.getStyleClass().add("support-scroll-content");
        ScrollPane scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setPrefViewportHeight(230);
        return scroll;
    }

    private static VBox section(String title, String body, String style) {
        return new VBox(3, label(title, "support-section-title"), label(body, style));
    }

    public static Label paragraph(String text) {
        return label(text, "support-copy");
    }

    private static Label label(String text, String style) {
        Label label = new Label(ThaiTypography.withWordBreaks(text));
        label.getStyleClass().add(style);
        label.setWrapText(true);
        label.setMinHeight(Label.USE_PREF_SIZE);
        label.setMaxWidth(Double.MAX_VALUE);
        return label;
    }
}
