# Byteforge Session Snapshot DB & Research References Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Add a SQLite-backed single-session snapshot and completed-runs history (`~/.cipherquest/byteforge.db`) with Continue/New Game UI in Byteforge, plus a verified research references document (`docs/research-references.md`).

**Architecture:** Add a focused `com.cipherquest.storage` package (`SessionDatabase`, `SessionSnapshot`, `CompletedRun`) using the existing `sqlite-jdbc` 3.51.0.0 dependency with two tables (`active_session` constrained to 1 row and `completed_runs`). Expose lightweight restore hooks on `ArchiveWalk`, `BaseLevel`/`Level`, `CampaignSet`, and `GameEngine`, coordinate auto-save/resume/victory-clear through `GameSession` and `ScreenNavigator`, and expose Continue/New Game controls on `MainMenuController`. Keep `ProgressSaveManager` untouched for backward compatibility.

**Tech Stack:** Java 25, JavaFX 25.0.1, SQLite (`org.xerial:sqlite-jdbc:3.51.0.0`), JUnit Jupiter 5.12.2, Maven Surefire 3.5.2.

**Spec:** Agreed in conversation on branch `feature/session-snapshot` (Approach 1: SQLite single active session + `completed_runs` history; clear active session on victory; plus `docs/research-references.md` with verified links).

## Global Constraints

- Java 25 (`maven.compiler.release=25`), JavaFX 25.0.1, `sqlite-jdbc:3.51.0.0`; add NO new runtime dependencies (only `maven-surefire-plugin:3.5.2` in `<build><plugins>`).
- Keep `ProgressSaveManager` and all existing tests (`ProgressSaveManagerTest`, `GameEngineTest`) passing without breaking existing signatures.
- Single active session only (`id = 1` in `active_session`); clearing the final checkpoint deletes `active_session` and inserts a row into `completed_runs`.
- All user-facing UI strings in Thai matching Byteforge's existing tone and `Kanit` styling.
- `docs/research-references.md` must contain only verified real URLs/DOIs.

## Review Focus

1. Corrupted or unreadable SQLite file at `dbPath`: `SessionDatabase.hasActiveSession()` returns `false` and `loadActiveSession()` returns `Optional.empty()` without throwing (tested in Task 2).
2. Saved 2D position `(walkX, walkY)` on a non-walkable tile or out of bounds: `ArchiveWalk.restore(...)` validates walkability and falls back to `map.spawn()` (tested in Task 3).
3. Saved `currentCheckpoint` out of range or locked: `GameEngine.restoreFromSnapshot(...)` unlocks checkpoints implied by `completedCheckpoints` and clamps `currentCheckpoint` to a valid unlocked checkpoint (tested in Task 3).
4. Victory screen initialized more than once for the same run: `GameSession.completeCurrentRun(int evidenceCount)` is idempotent per run via a `runRecorded` flag so `completed_runs` never receives duplicate rows (tested in Task 4).
5. All 5 campaigns already cleared: `CampaignSet.randomExcluding(Set<String> excludedIds)` falls back to `CampaignSet.random()` instead of failing (tested in Task 3).

---

### Task 1: Enable JUnit 5 in `pom.xml`

**Files:**
- Modify: `pom.xml:50-82`

**Interfaces:**
- Consumes: Existing `junit-jupiter:5.12.2` test dependency in `pom.xml`.
- Produces: Working `mvn test` execution for all JUnit 5 tests (`Tests run > 0`).

- [ ] **Step 1: Verify current `mvn test` skips JUnit 5 tests**

Run: `mvn test -Dtest=ProgressSaveManagerTest`
Expected: Maven defaults to `maven-surefire-plugin:2.12.4` and reports `Tests run: 0` (JUnit 5 Jupiter tests are not executed).

- [ ] **Step 2: Add `maven-surefire-plugin` version `3.5.2` to `pom.xml` under `<build><plugins>`**

```xml
            <plugin>
                <groupId>org.apache.maven.plugins</groupId>
                <artifactId>maven-surefire-plugin</artifactId>
                <version>3.5.2</version>
            </plugin>
```

- [ ] **Step 3: Run the existing test suite to verify JUnit 5 tests execute and pass**

Run: `mvn test`
Expected: `BUILD SUCCESS` with `Tests run > 0`, `Failures: 0`, `Errors: 0`.

- [ ] **Step 4: Commit**

```bash
git add pom.xml
git commit -m "build: configure maven-surefire-plugin 3.5.2 for JUnit 5"
```

---

### Task 2: SQLite `SessionSnapshot`, `CompletedRun`, and `SessionDatabase`

**Files:**
- Create: `src/main/java/com/cipherquest/storage/SessionSnapshot.java`
- Create: `src/main/java/com/cipherquest/storage/CompletedRun.java`
- Create: `src/main/java/com/cipherquest/storage/SessionDatabase.java`
- Test: `src/test/java/com/cipherquest/storage/SessionDatabaseTest.java`

**Interfaces:**
- Consumes: `ArchiveWalk.Facing`, `org.xerial:sqlite-jdbc` (`DriverManager`, `Connection`, `PreparedStatement`).
- Produces:
  - `public record SessionSnapshot(String username, String campaignId, int score, int hintsUsed, int currentCheckpoint, Set<Integer> completedCheckpoints, Set<Integer> unlockedCheckpoints, List<String> discoveredClueIds, boolean mainEndingUnlocked, int levelAttempts, int levelHintLevel, boolean levelHintUsed, double walkX, double walkY, ArchiveWalk.Facing walkFacing, double walkDistance, Set<String> collectedNoteIds, long updatedAtMillis)` (defensively copy collections in compact constructor).
  - `public record CompletedRun(long id, String campaignId, String username, int score, int hintsUsed, int evidenceCount, long completedAtMillis)`
  - `public final class SessionDatabase`:
    - `public SessionDatabase()` (defaults to `~/.cipherquest/byteforge.db`)
    - `public SessionDatabase(Path dbPath)`
    - `public Path dbPath()`
    - `public boolean hasActiveSession()`
    - `public void saveActiveSession(SessionSnapshot snapshot)`
    - `public Optional<SessionSnapshot> loadActiveSession()`
    - `public void clearActiveSession()`
    - `public void recordCompletedRun(CompletedRun run)`
    - `public List<CompletedRun> listCompletedRuns()`
    - `public Set<String> completedCampaignIds()`

- [ ] **Step 1: Write the failing test `SessionDatabaseTest.java`**

```java
package com.cipherquest.storage;

import com.cipherquest.exploration.ArchiveWalk;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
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
    void corruptedDatabaseFileDegradesGracefullyWithoutThrowing() throws Exception {
        Path dbPath = tempDir.resolve("corrupted.db");
        Files.writeString(dbPath, "not-a-valid-sqlite-database");

        SessionDatabase db = new SessionDatabase(dbPath);
        assertFalse(db.hasActiveSession());
        assertEquals(Optional.empty(), db.loadActiveSession());
        assertTrue(db.listCompletedRuns().isEmpty());
        assertTrue(db.completedCampaignIds().isEmpty());
    }
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `mvn test -Dtest=SessionDatabaseTest`
Expected: FAIL with compilation error (`package com.cipherquest.storage does not exist`).

- [ ] **Step 3: Implement `SessionSnapshot.java`, `CompletedRun.java`, and `SessionDatabase.java`**

- Create `SessionSnapshot` and `CompletedRun` records with null-safe collection normalization (`Set.copyOf`, `List.copyOf`).
- Implement `SessionDatabase`:
  - Read methods (`hasActiveSession`, `loadActiveSession`, `listCompletedRuns`, `completedCampaignIds`) return empty/false immediately if `Files.notExists(dbPath)` so read-only checks (like `ScreenFxmlLoadTest` loading `main-menu.fxml`) do not create files on disk.
  - On `saveActiveSession` / `recordCompletedRun` / `clearActiveSession`, create parent directories and execute DDL (`CREATE TABLE IF NOT EXISTS active_session (id INTEGER PRIMARY KEY CHECK (id = 1), ...)` and `CREATE TABLE IF NOT EXISTS completed_runs (id INTEGER PRIMARY KEY AUTOINCREMENT, ...)`).
  - Serialize integer sets and string lists cleanly (newline- or comma-separated with escaping or `String.join("\n", ...)` since note IDs and clue IDs have no newlines; use `Integer.parseInt` safely).
  - Catch `SQLException` gracefully in read methods so a corrupted/unreadable file returns `false` / `Optional.empty()` / empty list/set instead of crashing the app.

- [ ] **Step 4: Run test to verify it passes**

Run: `mvn test -Dtest=SessionDatabaseTest`
Expected: `BUILD SUCCESS` with 3 tests passed.

- [ ] **Step 5: Commit**

```bash
git add src/main/java/com/cipherquest/storage src/test/java/com/cipherquest/storage/SessionDatabaseTest.java
git commit -m "feat(storage): add SQLite SessionDatabase for active snapshot and completed runs"
```

---

### Task 3: Snapshot & Restore Hooks on `ArchiveWalk`, `Level`/`BaseLevel`, `CampaignSet`, and `GameEngine`

**Files:**
- Modify: `src/main/java/com/cipherquest/exploration/ArchiveWalk.java`
- Modify: `src/main/java/com/cipherquest/levels/Level.java`
- Modify: `src/main/java/com/cipherquest/levels/BaseLevel.java`
- Modify: `src/main/java/com/cipherquest/campaign/CampaignSet.java`
- Modify: `src/main/java/com/cipherquest/core/GameEngine.java`
- Test: `src/test/java/com/cipherquest/exploration/ArchiveWalkTest.java`
- Create: `src/test/java/com/cipherquest/core/SessionRestoreTest.java`

**Interfaces:**
- Consumes: `SessionSnapshot` from Task 2.
- Produces:
  - `ArchiveWalk`:
    - `public Set<String> collectedNoteIds()`
    - `public void restore(double savedX, double savedY, Facing savedFacing, double savedDistance, Set<String> noteIds, IntPredicate isUnlocked)`
  - `Level` / `BaseLevel`:
    - `default void restoreProgressState(int attempts, int hintLevel, boolean hintUsed) {}` on `Level`
    - `@Override public void restoreProgressState(int attempts, int hintLevel, boolean hintUsed)` on `BaseLevel`
  - `CampaignSet`:
    - `public static List<CampaignSet> all()`
    - `public static CampaignSet randomExcluding(Set<String> excludedIds)`
  - `GameEngine`:
    - `public void restoreFromSnapshot(SessionSnapshot snapshot)`

- [ ] **Step 1: Write the failing tests in `ArchiveWalkTest.java` and `SessionRestoreTest.java`**

Add to `ArchiveWalkTest.java`:
```java
    @Test
    void restoreAppliesValidCoordinatesOrFallsBackToSpawnWhenBlocked() {
        ArchiveMap map = ArchiveMap.load();
        var walk = new ArchiveWalk(map);
        walk.restore(12.5, 8.5, ArchiveWalk.Facing.WEST, 18.0, Set.of("01-note"), cp -> cp <= 2);
        assertEquals(12.5, walk.position().x(), 0.0001);
        assertEquals(8.5, walk.position().y(), 0.0001);
        assertEquals(ArchiveWalk.Facing.WEST, walk.facing());
        assertEquals(18.0, walk.distanceWalked(), 0.0001);
        assertEquals(Set.of("01-note"), walk.collectedNoteIds());

        // Tile (0, 0) is a wall: must fall back to map.spawn()
        walk.restore(0.5, 0.5, ArchiveWalk.Facing.NORTH, 5.0, Set.of(), cp -> cp == 1);
        assertEquals(map.spawn(), walk.position());
    }
```

Create `src/test/java/com/cipherquest/core/SessionRestoreTest.java`:
```java
package com.cipherquest.core;

import com.cipherquest.campaign.CampaignSet;
import com.cipherquest.exploration.ArchiveWalk;
import com.cipherquest.storage.SessionSnapshot;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

class SessionRestoreTest {

    @AfterEach
    void tearDown() {
        GameEngine.getInstance().clearListeners();
    }

    @Test
    void restoresEngineAndLevelProgressAndClampsInvalidCheckpoint() {
        GameEngine engine = GameEngine.getInstance();
        SessionSnapshot snapshot = new SessionSnapshot(
                "Agent", "lunar", 320, 2, 99,
                Set.of(1, 2), Set.of(1), List.of("clue-1"), false,
                4, 2, true, 10.5, 8.5, ArchiveWalk.Facing.NORTH, 12.0,
                Set.of("01-note"), System.currentTimeMillis()
        );

        engine.restoreFromSnapshot(snapshot);

        assertEquals(CampaignSet.fromId("lunar"), engine.getCampaign());
        assertEquals(320, engine.getPlayer().getScore());
        assertEquals(2, engine.getPlayer().getHintsUsed());
        assertTrue(engine.isCheckpointUnlocked(3));
        // Checkpoint 99 is invalid -> falls back to checkpoint 1 (or clamped valid unlocked checkpoint)
        assertTrue(engine.getCurrentCheckpoint() >= 1 && engine.getCurrentCheckpoint() <= engine.getTotalCheckpoints());
        assertTrue(engine.isCheckpointUnlocked(engine.getCurrentCheckpoint()));
        assertEquals(4, engine.getCurrentLevel().getAttempts());
        assertEquals(2, engine.getCurrentLevel().getHintLevel());
        assertTrue(engine.getCurrentLevel().hasUsedHint());
        assertEquals(GameState.PLAYING, engine.getGameState());
    }

    @Test
    void campaignRandomExcludingPrefersUnplayedAndFallsBackWhenAllCleared() {
        Set<String> allIds = CampaignSet.all().stream().map(CampaignSet::id).collect(Collectors.toSet());
        String onlyRemaining = allIds.iterator().next();
        Set<String> excluded = allIds.stream().filter(id -> !id.equals(onlyRemaining)).collect(Collectors.toSet());

        assertEquals(onlyRemaining, CampaignSet.randomExcluding(excluded).id());
        assertNotNull(CampaignSet.randomExcluding(allIds));
    }
}
```

- [ ] **Step 2: Run tests to verify they fail**

Run: `mvn test -Dtest=ArchiveWalkTest,SessionRestoreTest`
Expected: FAIL with missing methods (`restore`, `collectedNoteIds`, `restoreFromSnapshot`, `randomExcluding`, `all`).

- [ ] **Step 3: Implement the methods in `ArchiveWalk`, `Level`, `BaseLevel`, `CampaignSet`, and `GameEngine`**

- In `ArchiveWalk.java`:
  - `collectedNoteIds()` returns `Set.copyOf(collectedNotes)`.
  - `restore(...)` clears `collectedNotes` & `workshop`/`workshopNote`, sets `collectedNotes` to known map note IDs, sets `facing` (default `SOUTH` if null), sets `distance = Math.max(0, savedDistance)`, and checks `moveClear(savedX, savedY, 0, 0, false, isUnlocked)` (plus bounds check `0 <= savedX < map.width()` and `0 <= savedY < map.height()`). If valid, set `x = savedX; y = savedY`; otherwise fall back to `map.spawn()`.
- In `Level.java` and `BaseLevel.java`:
  - Add `restoreProgressState(int attempts, int hintLevel, boolean hintUsed)` clamping `attempts >= 0` and `hintLevel` within `[0, getMaxHintLevel()]`.
- In `CampaignSet.java`:
  - Add `all()` returning `SETS`, and `randomExcluding(Set<String> excludedIds)` filtering `SETS` by `!excludedIds.contains(set.id())` and falling back to `SETS` if empty.
- In `GameEngine.java`:
  - Add `restoreFromSnapshot(SessionSnapshot snapshot)` that restores `campaign`, creates/restores `Player`, unlocks `cp + 1` for each completed checkpoint `< totalCheckpoints`, restores `mainEndingUnlocked`, clamps `targetCp` to `[1, totalCheckpoints]` (falling back to highest unlocked checkpoint or `STARTING_CHECKPOINT` if invalid/locked), calls `loadCheckpoint(targetCp)`, and calls `currentLevel.restoreProgressState(...)`.

- [ ] **Step 4: Run tests to verify they pass**

Run: `mvn test -Dtest=ArchiveWalkTest,SessionRestoreTest`
Expected: `BUILD SUCCESS` with all tests in both classes passing.

- [ ] **Step 5: Commit**

```bash
git add src/main/java/com/cipherquest/exploration/ArchiveWalk.java \
        src/main/java/com/cipherquest/levels/Level.java \
        src/main/java/com/cipherquest/levels/BaseLevel.java \
        src/main/java/com/cipherquest/campaign/CampaignSet.java \
        src/main/java/com/cipherquest/core/GameEngine.java \
        src/test/java/com/cipherquest/exploration/ArchiveWalkTest.java \
        src/test/java/com/cipherquest/core/SessionRestoreTest.java
git commit -m "feat(core): add snapshot restore support to ArchiveWalk, BaseLevel, CampaignSet, and GameEngine"
```

---

### Task 4: Wire `SessionDatabase` into `GameSession`, `ScreenNavigator`, `ArchiveController`, and `Main`

**Files:**
- Modify: `src/main/java/com/cipherquest/core/GameSession.java`
- Modify: `src/main/java/com/cipherquest/ui/ScreenNavigator.java`
- Modify: `src/main/java/com/cipherquest/ui/exploration/ArchiveController.java`
- Modify: `src/main/java/com/cipherquest/Main.java`
- Test: `src/test/java/com/cipherquest/core/GameSessionPersistenceTest.java`

**Interfaces:**
- Consumes: `SessionDatabase`, `SessionSnapshot`, `CompletedRun`, `GameEngine.restoreFromSnapshot`, `CampaignSet.randomExcluding`, `ArchiveWalk.collectedNoteIds`.
- Produces on `GameSession`:
  - `public GameSession(GameEngine engine, SessionDatabase database)` (keep existing `public GameSession(GameEngine engine)` delegating to `new SessionDatabase()`)
  - `public boolean hasActiveSession()`
  - `public Optional<SessionSnapshot> activeSessionSummary()`
  - `public void start()` (chooses `CampaignSet.randomExcluding(database.completedCampaignIds())`, clears old active session if starting fresh, resets `runRecorded = false`, saves initial snapshot)
  - `public Optional<SessionSnapshot> resume()` (loads active snapshot from `database`, restores `engine`, resets `runRecorded = false`)
  - `public void saveSnapshot(ArchiveWalk walk)` (persists current `engine` + `level` + `walk` state to `database`; no-op if `engine.getPlayer() == null`)
  - `public void abandonActiveSession()` (calls `database.clearActiveSession()`)
  - `public void completeCurrentRun(int evidenceCount)` (idempotent via `runRecorded`: records `CompletedRun` and calls `database.clearActiveSession()`)
  - `public int clearedCampaignCount()`
  - `public int totalCampaignCount()`

- [ ] **Step 1: Write the failing test `GameSessionPersistenceTest.java`**

```java
package com.cipherquest.core;

import com.cipherquest.exploration.ArchiveMap;
import com.cipherquest.exploration.ArchiveWalk;
import com.cipherquest.storage.SessionDatabase;
import com.cipherquest.storage.SessionSnapshot;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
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
    void startSaveResumeAndCompleteRunArePersistedAndIdempotent() {
        SessionDatabase db = new SessionDatabase(tempDir.resolve("session.db"));
        GameEngine engine = GameEngine.getInstance();
        GameSession session = new GameSession(engine, db);

        assertFalse(session.hasActiveSession());
        session.start();
        assertTrue(session.hasActiveSession());

        ArchiveWalk walk = new ArchiveWalk(ArchiveMap.load(session.campaign()));
        walk.move(1, 0, 0.05, cp -> cp <= 1);
        session.saveSnapshot(walk);

        // Simulate restart: new GameSession instance reading same DB
        GameSession restarted = new GameSession(engine, db);
        SessionSnapshot resumed = restarted.resume().orElseThrow();
        assertEquals(walk.position().x(), resumed.walkX(), 0.0001);
        assertEquals(walk.position().y(), resumed.walkY(), 0.0001);

        // Completing the run clears active session and records exactly one CompletedRun even if called twice
        restarted.completeCurrentRun(5);
        restarted.completeCurrentRun(5);

        assertFalse(restarted.hasActiveSession());
        assertEquals(1, db.listCompletedRuns().size());
        assertEquals(1, restarted.clearedCampaignCount());
        assertEquals(Set.of(resumed.campaignId()), db.completedCampaignIds());
    }
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `mvn test -Dtest=GameSessionPersistenceTest`
Expected: FAIL with missing constructor/methods on `GameSession`.

- [ ] **Step 3: Implement persistence wiring in `GameSession`, `ScreenNavigator`, `ArchiveController`, and `Main`**

- Update `GameSession.java`:
  - Add `SessionDatabase database` field + `private boolean runRecorded` flag.
  - Keep `public GameSession(GameEngine engine)` using `new SessionDatabase()`, add `public GameSession(GameEngine engine, SessionDatabase database)`.
  - Implement `hasActiveSession()`, `activeSessionSummary()`, `start()`, `resume()`, `saveSnapshot(ArchiveWalk walk)`, `abandonActiveSession()`, `completeCurrentRun(int evidenceCount)`, `clearedCampaignCount()`, `totalCampaignCount()`.
  - Auto-save snapshot inside `submit(String input)`, `runCommand(String command)`, `runQuery(String query)`, `advance()`, and `revealHint()` when `engine.getGameState() != GameState.VICTORY` (passing `lastWalk` cached or null-safe fallback to existing snapshot walk fields if `walk == null`, and clearing active session only on `completeCurrentRun` or when `VICTORY` is reached). Better yet: track `ArchiveWalk` reference or provide `saveSnapshot(ArchiveWalk)` and call it from `ScreenNavigator` + `ArchiveController`, while `GameSession.saveProgressSnapshot()` preserves existing `walk` coordinates if `walk == null`!
- Update `ScreenNavigator.java`:
  - Add `public static void resumeExploration()` (loads `SESSION.resume()`, builds `ArchiveWalk` via `ArchiveMap.load(SESSION.campaign())`, restores walk state with `walk.restore(...)`, navigates to archive).
  - Add `public static void startNewExploration()` (calls `SESSION.abandonActiveSession()` then `startExploration()`).
  - Add `public static void saveCurrentSnapshot()` (calls `SESSION.saveSnapshot(archiveWalk)` when `archiveWalk != null` or engine is active).
  - Call `saveCurrentSnapshot()` before navigating away from archive/level (`navigateToCurrentLevel`, `continueAfterFeedback`, `navigateToMainMenu` when `archiveWalk != null` and not `VICTORY`).
- Update `ArchiveController.java`:
  - Call `ScreenNavigator.saveCurrentSnapshot()` in `completeNote(...)`, `showWorkshopReward(...)`, and when `archiveRoot.sceneProperty()` becomes `null`.
- Update `Main.java`:
  - In `stop()`, call `ScreenNavigator.saveCurrentSnapshot()` before `ScreenNavigator.stopAudio()`.

- [ ] **Step 4: Run test to verify it passes**

Run: `mvn test -Dtest=GameSessionPersistenceTest`
Expected: `BUILD SUCCESS` with test passing.

- [ ] **Step 5: Commit**

```bash
git add src/main/java/com/cipherquest/core/GameSession.java \
        src/main/java/com/cipherquest/ui/ScreenNavigator.java \
        src/main/java/com/cipherquest/ui/exploration/ArchiveController.java \
        src/main/java/com/cipherquest/Main.java \
        src/test/java/com/cipherquest/core/GameSessionPersistenceTest.java
git commit -m "feat(session): wire automatic session snapshot persistence and victory run recording"
```

---

### Task 5: Main Menu Continue / New Game UI & Victory Screen Integration

**Files:**
- Modify: `src/main/resources/fxml/main-menu.fxml`
- Modify: `src/main/resources/css/main-menu.css`
- Modify: `src/main/java/com/cipherquest/ui/menu/MainMenuController.java`
- Modify: `src/main/java/com/cipherquest/ui/menu/VictoryScreenController.java`

**Interfaces:**
- Consumes: `ScreenNavigator.session()`, `ScreenNavigator.resumeExploration()`, `ScreenNavigator.startNewExploration()`, `ScreenNavigator.startExploration()`, `GameSession.hasActiveSession()`, `GameSession.activeSessionSummary()`, `GameSession.completeCurrentRun(int)`, `GameSession.clearedCampaignCount()`, `GameSession.totalCampaignCount()`.
- Produces: Main Menu UI displaying Continue/New Game when a snapshot exists and campaign completion counter when runs have been cleared; Victory screen recording the completed run once.

- [ ] **Step 1: Update `main-menu.fxml` and `main-menu.css`**

- In `main-menu.fxml`:
  - Add `fx:id="startButton"` (`text="เข้าสู่โถง  →"`, `onAction="#onStartGame"`)
  - Add `fx:id="newGameButton"` (`text="เริ่มใหม่"`, `onAction="#onNewGame"`, `styleClass="hero-secondary"`, initially hidden/unmanaged when no active session)
  - Add `fx:id="sessionStatusLabel"` (`styleClass="hero-session-status"`, initially hidden/unmanaged, showing either active snapshot summary `แคมเปญ <id> · ด่าน X/7 · คะแนน Y` or cleared campaigns `เคลียร์แล้ว X / 5 แคมเปญ`).
- In `main-menu.css`:
  - Style `.hero-session-status` to match the existing `#c8c8de` / `#bfef67` palette in `Kanit`.

- [ ] **Step 2: Update `MainMenuController.java` and `VictoryScreenController.java`**

- In `MainMenuController.initialize()`:
  - Check `ScreenNavigator.session().activeSessionSummary()`.
  - If present: set `startButton.setText("เล่นต่อ  →")`, show `newGameButton`, and set `sessionStatusLabel` to `"แคมเปญ " + summary.campaignId() + " · ด่าน " + summary.currentCheckpoint() + "/" + total + " · " + summary.score() + " คะแนน"`.
  - Else: keep `startButton.setText("เข้าสู่โถง  →")`, hide `newGameButton`, and if `clearedCampaignCount() > 0`, show `"เคลียร์แล้ว " + cleared + " / " + totalCampaigns + " แคมเปญ"` in `sessionStatusLabel`.
- In `MainMenuController`:
  - `onStartGame()`: if `hasActiveSession()` call `ScreenNavigator.resumeExploration()`, else `ScreenNavigator.startExploration()`.
  - `@FXML private void onNewGame()`: play `CONNECT`, call `ScreenNavigator.startNewExploration()`.
- In `VictoryScreenController.initialize()`:
  - After computing `evidenceCount`, call `ScreenNavigator.session().completeCurrentRun(evidenceCount)`.

- [ ] **Step 3: Run full test suite (`mvn test`)**

Run: `mvn test`
Expected: `BUILD SUCCESS` — all unit tests and FXML tests (`MainMenuFxmlTest`, `ScreenFxmlLoadTest`, `CampaignPlaythroughTest`, `SessionDatabaseTest`, `SessionRestoreTest`, `GameSessionPersistenceTest`, `ArchiveWalkTest`, etc.) pass with `Failures: 0`, `Errors: 0`.

- [ ] **Step 4: Commit**

```bash
git add src/main/resources/fxml/main-menu.fxml \
        src/main/resources/css/main-menu.css \
        src/main/java/com/cipherquest/ui/menu/MainMenuController.java \
        src/main/java/com/cipherquest/ui/menu/VictoryScreenController.java
git commit -m "feat(ui): add Continue/New Game controls to Main Menu and record victory runs"
```

---

### Task 6: Write Research References Document (`docs/research-references.md`)

**Files:**
- Create: `docs/research-references.md`

**Interfaces:**
- Produces: Thai-language research rationale & verified references document ready to adapt into Chapter 1–2 of the project report.

- [ ] **Step 1: Create `docs/research-references.md`**

Include the following sections in Thai:
1. **เหตุผลและแรงจูงใจในการพัฒนาเกม Byteforge (Research Rationale)** — explaining Intrinsic Motivation & Enjoyment, Flow State, Cognitive Load reduction, Safe Sandbox (`just-bash` & in-memory SQLite), and Immediate Feedback across Cryptography, Linux CLI, and SQL.
2. **การเชื่อมโยงหลักการวิจัยสู่กลไกเกมและระบบฐานข้อมูล Snapshot** — explaining how 2D Archive exploration, the 3 puzzle domains (Passkey/Caesar, Terminal/Linux, SQL Workbench), and the SQLite `active_session` + `completed_runs` persistence architecture support continuous learning across sessions and post-completion analysis.
3. **งานวิจัยและระบบต้นแบบที่เกี่ยวข้อง (Related Works & Verified References)** with exact clickable links/DOIs:
   - Schildgen, J. (2014). *SQL Island: An Adventure Game to Learn the Database Language SQL*. 8th European Conference on Games Based Learning (ECGBL 2014).
     - Paper: https://www.researchgate.net/publication/281650391_SQL_Island_An_Adventure_Game_to_Learn_the_Database_Language_SQL
     - Play Online: https://sql-island.de/
     - GitHub: https://github.com/jschildgen/sql-island
   - Irvine, C. E., Thompson, M. F., & Allen, K. (2005). *CyberCIEGE: Gaming for Information Assurance*. *IEEE Security & Privacy*, 3(3), 61–64.
     - DOI: https://doi.org/10.1109/MSP.2005.64
   - Ng, C. Y., & Hasan, M. K. B. (2024). *Cybersecurity serious games development: A systematic review*. *Computers & Security*.
     - DOI: https://doi.org/10.1016/j.cose.2024.104307
   - OverTheWire Community. *Bandit Wargame (Linux Command-Line Training)*.
     - Website: https://overthewire.org/wargames/bandit/

- [ ] **Step 2: Verify links and markdown formatting**

Check `docs/research-references.md` manually to confirm every URL/DOI matches the verified sources above and contains no placeholder links.

- [ ] **Step 3: Commit**

```bash
git add docs/research-references.md
git commit -m "docs: add research rationale and verified references"
```
