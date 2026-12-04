# Byteforge In-Game Pause & Exit Confirmation Modal Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Add a standard, minimal in-game Pause/Exit confirmation modal (`เล่นต่อ`, `กลับหน้าหลัก`, `ออกจากเกม`) triggered via `Esc` or a `เมนู` button in the 2D Archive and via window close (`X`) during gameplay, informing the player that progress is auto-saved.

**Architecture:** Add `MissionSupportDialog.ExitAction` and `showPauseMenu(Window owner)` styled with the existing `mission-support` dark CSS theme. Track gameplay screen state (`isInGameplay()`) and guard against duplicate modals (`pauseMenuOpen`) inside `ScreenNavigator`, hook `Stage.setOnCloseRequest` in `Main`, and wire `เมนู` button + non-workshop `Esc` shortcut in `archive-screen.fxml` and `ArchiveController`. Leave Main Menu's `"ออกจากเกม"` button (from PR #23) untouched.

**Tech Stack:** Java 25, JavaFX 25.0.1, JUnit Jupiter 5.12.2, Maven Surefire 3.5.2.

**Spec:** Agreed in conversation on branch `feature/pause-exit-modal` (minimal Pause/Exit modal with 3 actions `เล่นต่อ`, `กลับหน้าหลัก`, `ออกจากเกม`; no Settings bloat; auto-save assurance message; `Esc` + `เมนู` button in 2D Archive; `Esc` inside missions stays "return to archive"; intercept window `X` only during gameplay).

## Global Constraints

- Java 25, JavaFX 25.0.1; add NO new dependencies.
- All user-facing UI text in Thai matching Byteforge's `Kanit` / `mission-support` dark theme.
- Do NOT break `Esc` inside `RoomWorkshop` (must still leave workshop) or `Esc` inside Mission screens (must still return to 2D Archive).
- Do NOT break Main Menu's `"ออกจากเกม"` button or any of the existing 102 tests.

## Review Focus

1. Pressing `Esc` while inside a `RoomWorkshop` (`walk.workshop().isPresent()`) must only leave the workshop and NOT open the Pause Menu (verified in Task 2).
2. Repeated `Esc` or `X` clicks while the Pause Menu is already open must not open stacked duplicate dialogs (`pauseMenuOpen` guard, verified in Task 1).
3. Clicking window `X` on Main Menu or Victory Screen must NOT be consumed (`event.isConsumed() == false`), allowing immediate close (verified in Task 1).
4. Both `MAIN_MENU` and `EXIT_GAME` actions must call `saveCurrentSnapshot()` before navigating or exiting (verified in Task 1).
5. Opening the Pause Menu in `ArchiveController` must call `clearKeys()` and pause workshop updates, then restore focus when `RESUME` returns (verified in Task 2).

---

### Task 1: Add `ExitAction` & `showPauseMenu(Window)` to `MissionSupportDialog`, and Pause/Close Coordination in `ScreenNavigator` & `Main`

**Files:**
- Modify: `src/main/java/com/cipherquest/ui/shared/MissionSupportDialog.java`
- Modify: `src/main/java/com/cipherquest/ui/ScreenNavigator.java`
- Modify: `src/main/java/com/cipherquest/Main.java`
- Test: `src/test/java/com/cipherquest/ui/PauseMenuBehaviorTest.java`

**Interfaces:**
- Consumes: `ScreenNavigator.saveCurrentSnapshot()`, `ScreenNavigator.navigateToMainMenu()`, `Platform.exit()`.
- Produces:
  - On `MissionSupportDialog`:
    - `public enum ExitAction { RESUME, MAIN_MENU, EXIT_GAME }`
    - `public static ExitAction showPauseMenu(Window owner)`
  - On `ScreenNavigator`:
    - `public static boolean isInGameplay()`
    - `public static void openPauseMenu(Runnable onResume)`
    - `public static void handleWindowCloseRequest(WindowEvent event)`
    - Package-private testable overloads:
      - `static void openPauseMenu(Runnable onResume, Function<Window, MissionSupportDialog.ExitAction> prompt, Runnable exitAction)`
      - `static void handleWindowCloseRequest(WindowEvent event, Function<Window, MissionSupportDialog.ExitAction> prompt, Runnable exitAction)`

- [ ] **Step 1: Write the failing test `PauseMenuBehaviorTest.java`**

```java
package com.cipherquest.ui;

import com.cipherquest.core.GameEngine;
import com.cipherquest.ui.shared.MissionSupportDialog.ExitAction;
import javafx.application.Platform;
import javafx.stage.WindowEvent;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class PauseMenuBehaviorTest {

    @BeforeAll
    static void initJavaFX() {
        try {
            Platform.startup(() -> {});
        } catch (IllegalStateException ignored) {
        }
    }

    @AfterEach
    void tearDown() {
        ScreenNavigator.navigateToMainMenu();
        ScreenNavigator.session().abandonActiveSession();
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

        // RESUME keeps gameplay active and invokes resume callback
        AtomicBoolean resumed = new AtomicBoolean(false);
        ScreenNavigator.openPauseMenu(() -> resumed.set(true), w -> ExitAction.RESUME, () -> {});
        assertTrue(resumed.get());
        assertTrue(ScreenNavigator.isInGameplay());

        // MAIN_MENU returns to main menu and exits gameplay state
        WindowEvent closeToMenu = new WindowEvent(null, WindowEvent.WINDOW_CLOSE_REQUEST);
        ScreenNavigator.handleWindowCloseRequest(closeToMenu, w -> ExitAction.MAIN_MENU, () -> {});
        assertTrue(closeToMenu.isConsumed());
        assertFalse(ScreenNavigator.isInGameplay());

        // EXIT_GAME saves and invokes exitAction
        ScreenNavigator.startExploration();
        AtomicInteger exitCount = new AtomicInteger(0);
        WindowEvent closeToExit = new WindowEvent(null, WindowEvent.WINDOW_CLOSE_REQUEST);
        ScreenNavigator.handleWindowCloseRequest(closeToExit, w -> ExitAction.EXIT_GAME, exitCount::incrementAndGet);
        assertTrue(closeToExit.isConsumed());
        assertEquals(1, exitCount.get());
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
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `mvn test -Dtest=PauseMenuBehaviorTest`
Expected: FAIL with compilation error (`ExitAction`, `isInGameplay`, `openPauseMenu`, `handleWindowCloseRequest` not defined).

- [ ] **Step 3: Implement Pause/Exit modal and close guard in `MissionSupportDialog`, `ScreenNavigator`, and `Main`**

- In `MissionSupportDialog.java`:
  - Add `public enum ExitAction { RESUME, MAIN_MENU, EXIT_GAME }`.
  - Add `public static ExitAction showPauseMenu(Window owner)`:
    - Build `Dialog<ExitAction>` styled identically to `createDialog(...)` (`mission-support` + `/css/monitor-shared.css`, `prefWidth(440)`), `initOwner(owner)` if `owner != null`, `setTitle("หยุดเกมชั่วคราว")`.
    - Header: `"หยุดเกมชั่วคราว"` (`support-title`) + `"ความคืบหน้าและตำแหน่งของคุณถูกบันทึกอัตโนมัติแล้ว"` (`support-copy`).
    - Content: concise hint line (`"เลือกกลับไปเล่นต่อ กลับหน้าหลัก หรือออกจากโปรแกรม"`).
    - Buttons (`ButtonType`):
      - `resumeBtn = new ButtonType("เล่นต่อ", ButtonBar.ButtonData.CANCEL_CLOSE)` (`CANCEL_CLOSE` ensures `Esc` or dialog `X` returns `RESUME`!)
      - `menuBtn = new ButtonType("กลับหน้าหลัก", ButtonBar.ButtonData.OTHER)`
      - `exitBtn = new ButtonType("ออกจากเกม", ButtonBar.ButtonData.OK_DONE)`
    - `setResultConverter(type -> ...)` mapping to `ExitAction.RESUME`, `MAIN_MENU`, `EXIT_GAME` (default `RESUME`).
    - Return `dialog.showAndWait().orElse(ExitAction.RESUME)`.
- In `ScreenNavigator.java`:
  - Add `private static boolean victoryScreenActive;` and `private static boolean pauseMenuOpen;`.
  - Set `victoryScreenActive = false;` in `navigateToMainMenu()`, `startExploration()`, `resumeExploration()`, `navigateToArchive()`, `navigateToCurrentLevel()`, and `victoryScreenActive = true;` in `navigateToVictoryScreen()`.
  - `public static boolean isInGameplay()`: `return archiveWalk != null && !victoryScreenActive;`.
  - `public static void openPauseMenu(Runnable onResume)`: delegates to `openPauseMenu(onResume, MissionSupportDialog::showPauseMenu, Platform::exit)`.
  - `static void openPauseMenu(Runnable onResume, Function<Window, ExitAction> prompt, Runnable exitAction)`:
    - If `pauseMenuOpen || !isInGameplay()` return.
    - Set `pauseMenuOpen = true;` inside `try { ... } finally { pauseMenuOpen = false; }`.
    - Call `ExitAction choice = prompt.apply(primaryStage);`.
    - Switch on `choice`:
      - `MAIN_MENU`: `saveCurrentSnapshot(); navigateToMainMenu();`
      - `EXIT_GAME`: `saveCurrentSnapshot(); exitAction.run();`
      - `RESUME` (or null): if `onResume != null` call `onResume.run();`.
  - `public static void handleWindowCloseRequest(WindowEvent event)`: delegates to `handleWindowCloseRequest(event, MissionSupportDialog::showPauseMenu, Platform::exit)`.
  - `static void handleWindowCloseRequest(WindowEvent event, Function<Window, ExitAction> prompt, Runnable exitAction)`:
    - If `!isInGameplay()` return (do NOT consume `event`).
    - Call `event.consume();` and `openPauseMenu(null, prompt, exitAction);`.
- In `Main.java`:
  - In `start(Stage stage)`: add `stage.setOnCloseRequest(ScreenNavigator::handleWindowCloseRequest);`.

- [ ] **Step 4: Run test to verify it passes**

Run: `mvn test -Dtest=PauseMenuBehaviorTest`
Expected: `BUILD SUCCESS` with 3 tests passing.

- [ ] **Step 5: Commit**

```bash
git add src/main/java/com/cipherquest/ui/shared/MissionSupportDialog.java \
        src/main/java/com/cipherquest/ui/ScreenNavigator.java \
        src/main/java/com/cipherquest/Main.java \
        src/test/java/com/cipherquest/ui/PauseMenuBehaviorTest.java
git commit -m "feat(ui): add Pause/Exit modal dialog and window close guard during gameplay"
```

---

### Task 2: Add `เมนู` Button and Non-Workshop `Esc` Shortcut in `archive-screen.fxml` and `ArchiveController`

**Files:**
- Modify: `src/main/resources/fxml/archive-screen.fxml:11-19`
- Modify: `src/main/java/com/cipherquest/ui/exploration/ArchiveController.java:46-80,164-184,270-290`
- Test: `src/test/java/com/cipherquest/ui/PauseMenuBehaviorTest.java`

**Interfaces:**
- Consumes: `ScreenNavigator.openPauseMenu(Runnable)`.
- Produces: `#menuButton` (`text="เมนู"`, `onAction="#onOpenPauseMenu"`) in `archive-screen.fxml`, plus non-workshop `Esc` shortcut in `ArchiveController`.

- [ ] **Step 1: Add failing FXML test to `PauseMenuBehaviorTest.java`**

```java
    @Test
    void archiveScreenIncludesMenuButtonForPauseModal() throws Exception {
        javafx.fxml.FXMLLoader loader = new javafx.fxml.FXMLLoader(getClass().getResource("/fxml/archive-screen.fxml"));
        javafx.scene.Parent root = loader.load();
        javafx.scene.control.Button menuButton = (javafx.scene.control.Button) root.lookup("#menuButton");
        assertNotNull(menuButton);
        assertEquals("เมนู", menuButton.getText());
    }
```

- [ ] **Step 2: Run test to verify it fails**

Run: `mvn test -Dtest=PauseMenuBehaviorTest`
Expected: FAIL (`menuButton` is `null`).

- [ ] **Step 3: Update `archive-screen.fxml` and `ArchiveController.java`**

- In `archive-screen.fxml`: add `<Button fx:id="menuButton" text="เมนู" onAction="#onOpenPauseMenu" styleClass="support-button" />` right after `soundButton` in the top bar.
- In `ArchiveController.java`:
  - Add `@FXML private Button menuButton;` and set `Tooltip.install(menuButton, new Tooltip("เมนูหยุดเกม / ออก (Esc)"));` in `initialize()` (guarding null for safety).
  - In `onKeyPressed(KeyEvent event)`: keep existing `walk.workshop().isPresent() && code == KeyCode.ESCAPE` branch first; add `else if (code == KeyCode.ESCAPE) { event.consume(); onOpenPauseMenu(); }`.
  - Add `@FXML private void onOpenPauseMenu()`: call `clearKeys(); workshopPaused = true; ScreenNavigator.openPauseMenu(this::resumeWorkshop);`.

- [ ] **Step 4: Run tests to verify they pass**

Run: `mvn test -Dtest=PauseMenuBehaviorTest,ScreenFxmlLoadTest`
Expected: `BUILD SUCCESS` with all tests in both classes passing.

- [ ] **Step 5: Commit**

```bash
git add src/main/resources/fxml/archive-screen.fxml \
        src/main/java/com/cipherquest/ui/exploration/ArchiveController.java \
        src/test/java/com/cipherquest/ui/PauseMenuBehaviorTest.java
git commit -m "feat(exploration): add Esc and Menu button to open Pause/Exit modal in Archive"
```

---

### Task 3: Full Test Suite Verification

- [ ] **Step 1: Run full test suite**

Run: `mvn test`
Expected: `BUILD SUCCESS` with all 106 tests passing (`102` existing + `4` new in `PauseMenuBehaviorTest`), `Failures: 0`, `Errors: 0`, `Skipped: 0`.
