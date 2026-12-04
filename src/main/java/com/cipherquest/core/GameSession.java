package com.cipherquest.core;

import com.cipherquest.campaign.CampaignSet;
import com.cipherquest.clues.Clue;
import com.cipherquest.exploration.ArchiveMap;
import com.cipherquest.exploration.ArchiveWalk;
import com.cipherquest.knowledge.SqlKnowledgeCenter;
import com.cipherquest.knowledge.SqlTopic;
import com.cipherquest.levels.Level;
import com.cipherquest.levels.caesar.CaesarLevel;
import com.cipherquest.levels.database.DatabaseLevel;
import com.cipherquest.levels.database.QueryResult;
import com.cipherquest.levels.linux.LinuxLevel;
import com.cipherquest.levels.linux.VirtualTerminal;
import com.cipherquest.player.Player;
import com.cipherquest.storage.CompletedRun;
import com.cipherquest.storage.SessionDatabase;
import com.cipherquest.storage.SessionSnapshot;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.IntStream;

public final class GameSession {
    private static final System.Logger LOGGER = System.getLogger(GameSession.class.getName());
    private final GameEngine engine;
    private final SessionDatabase database;
    private final SqlKnowledgeCenter knowledgeCenter = new SqlKnowledgeCenter();
    private ArchiveWalk lastWalk;
    private boolean persistenceActive;
    private boolean runRecorded;

    public GameSession(GameEngine engine) {
        this(engine, new SessionDatabase());
    }

    public GameSession(GameEngine engine, SessionDatabase database) {
        this.engine = Objects.requireNonNull(engine, "engine cannot be null");
        this.database = Objects.requireNonNull(database, "database cannot be null");
    }

    public boolean hasActiveSession() {
        return database.hasActiveSession();
    }

    public Optional<SessionSnapshot> activeSessionSummary() {
        return database.loadActiveSession();
    }

    public ArchiveWalk start() {
        database.loadActiveSession();
        CampaignSet selected = CampaignSet.randomExcluding(database.completedCampaignIds());
        ArchiveWalk walk = new ArchiveWalk(ArchiveMap.load(selected));
        engine.startNewGame("Agent", selected);
        saveSnapshot(walk);
        runRecorded = false;
        return walk;
    }

    public Optional<SessionSnapshot> resume() {
        Optional<SessionSnapshot> loaded = database.loadActiveSession();
        loaded.ifPresent(snapshot -> {
            runRecorded = false;
            persistenceActive = true;
            lastWalk = null;
            engine.restoreFromSnapshot(snapshot);
        });
        return loaded;
    }

    public void saveSnapshot(ArchiveWalk walk) {
        Player player = engine.getPlayer();
        if (player == null || engine.getGameState() == GameState.NOT_STARTED
                || engine.getGameState() == GameState.VICTORY || engine.isMainEndingUnlocked()) {
            return;
        }
        ArchiveWalk effectiveWalk = walk != null ? walk : lastWalk;
        String campaignId = engine.getCampaign().id();
        Optional<SessionSnapshot> previous = effectiveWalk == null ? database.loadActiveSession()
                .filter(existing -> existing.campaignId().equals(campaignId)) : Optional.empty();

        double walkX;
        double walkY;
        ArchiveWalk.Facing walkFacing;
        double walkDistance;
        Set<String> collectedNoteIds;
        if (effectiveWalk != null) {
            ArchiveMap.Position pos = effectiveWalk.position();
            walkX = pos.x();
            walkY = pos.y();
            walkFacing = effectiveWalk.facing();
            walkDistance = effectiveWalk.distanceWalked();
            collectedNoteIds = effectiveWalk.collectedNoteIds();
        } else if (previous.isPresent()) {
            SessionSnapshot prev = previous.get();
            walkX = prev.walkX();
            walkY = prev.walkY();
            walkFacing = prev.walkFacing();
            walkDistance = prev.walkDistance();
            collectedNoteIds = prev.collectedNoteIds();
        } else {
            ArchiveMap.Position spawn = ArchiveMap.load(engine.getCampaign()).spawn();
            walkX = spawn.x();
            walkY = spawn.y();
            walkFacing = ArchiveWalk.Facing.SOUTH;
            walkDistance = 0.0;
            collectedNoteIds = Set.of();
        }

        Level level = engine.getCurrentLevel();
        int levelAttempts = level != null ? level.getAttempts() : 0;
        int levelHintLevel = level != null ? level.getHintLevel() : 0;
        boolean levelHintUsed = level != null && level.hasUsedHint();

        SessionSnapshot snapshot = new SessionSnapshot(
                player.getUsername(),
                campaignId,
                player.getScore(),
                player.getHintsUsed(),
                engine.getCurrentCheckpoint(),
                player.getCompletedCheckpoints(),
                player.getUnlockedCheckpoints(),
                List.copyOf(player.getClueArchive().getDiscoveredClueIds()),
                engine.isMainEndingUnlocked(),
                levelAttempts,
                levelHintLevel,
                levelHintUsed,
                walkX,
                walkY,
                walkFacing,
                walkDistance,
                collectedNoteIds,
                System.currentTimeMillis()
        );
        database.saveActiveSession(snapshot);
        lastWalk = effectiveWalk;
        persistenceActive = true;
    }

    public boolean completeCurrentRun(int evidenceCount) {
        if (runRecorded) {
            return true;
        }
        if (!persistenceActive || engine.getPlayer() == null || engine.getGameState() != GameState.VICTORY) {
            return false;
        }
        Player player = engine.getPlayer();
        CompletedRun run = new CompletedRun(
                0,
                engine.getCampaign().id(),
                player.getUsername(),
                player.getScore(),
                player.getHintsUsed(),
                Math.max(0, evidenceCount),
                System.currentTimeMillis()
        );
        try {
            database.finishActiveSession(run);
        } catch (SessionDatabase.StorageException e) {
            LOGGER.log(System.Logger.Level.WARNING, "Could not save completed run", e);
            return false;
        }
        runRecorded = true;
        persistenceActive = false;
        lastWalk = null;
        return true;
    }

    public int clearedCampaignCount() {
        return database.completedCampaignIds().size();
    }

    public int totalCampaignCount() {
        return CampaignSet.all().size();
    }

    public CampaignSet campaign() {
        return engine.getCampaign();
    }

    public CampaignProgress campaignProgress() {
        int score = engine.getPlayer() == null ? 0 : engine.getPlayer().getScore();
        List<CheckpointStatus> checkpoints = IntStream.rangeClosed(1, engine.getTotalCheckpoints())
                .mapToObj(this::checkpointStatus)
                .toList();
        return new CampaignProgress(score, checkpoints);
    }

    public boolean enterCheckpoint(int checkpoint) {
        if (checkpointStatus(checkpoint) != CheckpointStatus.AVAILABLE) {
            return false;
        }
        if (engine.getCurrentCheckpoint() == checkpoint && engine.getGameState() == GameState.PLAYING) {
            return true;
        }
        return engine.selectCheckpoint(checkpoint);
    }

    private CheckpointStatus checkpointStatus(int checkpoint) {
        if (!engine.isCheckpointUnlocked(checkpoint)) {
            return CheckpointStatus.LOCKED;
        }
        return engine.getPlayer().hasCompletedCheckpoint(checkpoint)
                ? CheckpointStatus.COMPLETED
                : CheckpointStatus.AVAILABLE;
    }

    public Optional<Mission> currentMission() {
        return Optional.ofNullable(engine.getCurrentLevel()).map(level -> new Mission(
                level.getCheckpointId(), engine.getTotalCheckpoints(), level.getTitle(),
                level.getDescription(), level.getScreenType()));
    }

    public Optional<PasskeyBrief> passkeyBrief() {
        if (engine.getCurrentLevel() instanceof CaesarLevel level) {
            return Optional.of(new PasskeyBrief(level.getCiphertext()));
        }
        return Optional.empty();
    }

    public String terminalPath() {
        String home = VirtualTerminal.HOME;
        String path = engine.getCurrentLevel() instanceof LinuxLevel level
                ? level.getTerminal().getCurrentPath()
                : home;
        return path.equals(home) || path.startsWith(home + "/") ? "~" + path.substring(home.length()) : path;
    }

    public Optional<SqlBrief> sqlBrief() {
        if (engine.getCurrentLevel() instanceof DatabaseLevel level) {
            return Optional.of(new SqlBrief(level.getTask(), level.getDbEnvironment().getTableNames()));
        }
        return Optional.empty();
    }

    public AnswerResult submit(String input) {
        AnswerResult result = engine.submitAnswer(input);
        if (persistenceActive) {
            if (engine.getGameState() == GameState.VICTORY) {
                int evidenceCount = lastWalk != null
                        ? lastWalk.collectedEvidenceCount()
                        : engine.getPlayer().getDiscoveredMainClues().size();
                completeCurrentRun(evidenceCount);
            } else {
                saveSnapshot(lastWalk);
            }
        }
        return result;
    }

    public TerminalSubmission runCommand(String command) {
        if (!(engine.getCurrentLevel() instanceof LinuxLevel level)) {
            return new TerminalSubmission(AnswerResult.error("ยังไม่ได้เปิดเทอร์มินัล"), false);
        }
        AnswerResult answer = submit(command);
        boolean clear = answer.getStatus() != AnswerResult.Status.ERROR && level.getTerminal().isClearRequested();
        return new TerminalSubmission(answer, clear);
    }

    public SqlSubmission runQuery(String query) {
        if (!(engine.getCurrentLevel() instanceof DatabaseLevel level)) {
            return new SqlSubmission(AnswerResult.error("ยังไม่ได้เปิดภารกิจ SQL"), null);
        }
        AnswerResult answer = submit(query);
        QueryResult result = answer.getStatus() == AnswerResult.Status.ERROR ? null : level.getLastQueryResult();
        return new SqlSubmission(answer, result);
    }

    public boolean advance() {
        boolean advanced = engine.advanceToNextCheckpoint();
        if (advanced && persistenceActive) {
            saveSnapshot(lastWalk);
        }
        return advanced;
    }

    public HintProgress hintProgress() {
        Level level = engine.getCurrentLevel();
        if (level == null) {
            return new HintProgress(List.of(), 0, false);
        }
        List<String> hints = level.getHints();
        int shown = Math.min(level.getHintLevel(), hints.size());
        boolean canReveal = engine.getGameState() == GameState.PLAYING && shown < hints.size();
        return new HintProgress(List.copyOf(hints.subList(0, shown)), hints.size(), canReveal);
    }

    public HintProgress revealHint() {
        if (hintProgress().canReveal()) {
            engine.requestHint();
            if (persistenceActive) {
                saveSnapshot(lastWalk);
            }
        }
        return hintProgress();
    }

    public List<SqlTopic> currentSqlTopics() {
        return knowledgeCenter.findTopicsForLevel(engine.getCurrentLevel());
    }

    public List<Clue> discoveredClues() {
        if (engine.getPlayer() == null) {
            return List.of();
        }
        return engine.getPlayer().getClueArchive().getAllDiscoveredClues();
    }

    public Optional<Clue> currentMissionClue() {
        if (engine.getPlayer() == null) {
            return Optional.empty();
        }
        return engine.getPlayer().getClueArchive().findDiscoveredMainClue(engine.getCurrentCheckpoint());
    }

    public record Mission(int checkpoint, int total, String title, String description, Level.ScreenType screenType) {}

    public enum CheckpointStatus { LOCKED, AVAILABLE, COMPLETED }

    public record CampaignProgress(int score, List<CheckpointStatus> checkpoints) {
        public CheckpointStatus status(int checkpoint) {
            return checkpoint >= 1 && checkpoint <= checkpoints.size()
                    ? checkpoints.get(checkpoint - 1)
                    : CheckpointStatus.LOCKED;
        }
    }

    public record PasskeyBrief(String ciphertext) {}

    public record HintProgress(List<String> revealed, int total, boolean canReveal) {}

    public record SqlBrief(String task, List<String> tables) {}

    public record SqlSubmission(AnswerResult answer, QueryResult result) {}

    public record TerminalSubmission(AnswerResult answer, boolean clearOutput) {}
}
