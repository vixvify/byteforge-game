package com.cipherquest.storage;

import com.cipherquest.exploration.ArchiveWalk;
import org.sqlite.SQLiteConfig;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

public final class SessionDatabase {

    private static final String CREATE_ACTIVE_SESSION_SQL = """
            CREATE TABLE IF NOT EXISTS active_session (
                id INTEGER PRIMARY KEY CHECK (id = 1),
                username TEXT NOT NULL,
                campaign_id TEXT NOT NULL,
                score INTEGER NOT NULL,
                hints_used INTEGER NOT NULL,
                current_checkpoint INTEGER NOT NULL,
                completed_checkpoints TEXT NOT NULL,
                unlocked_checkpoints TEXT NOT NULL,
                discovered_clues TEXT NOT NULL,
                main_ending_unlocked INTEGER NOT NULL,
                level_attempts INTEGER NOT NULL,
                level_hint_level INTEGER NOT NULL,
                level_hint_used INTEGER NOT NULL,
                walk_x REAL NOT NULL,
                walk_y REAL NOT NULL,
                walk_facing TEXT NOT NULL,
                walk_distance REAL NOT NULL,
                collected_notes TEXT NOT NULL,
                updated_at INTEGER NOT NULL
            )
            """;

    private static final String CREATE_COMPLETED_RUNS_SQL = """
            CREATE TABLE IF NOT EXISTS completed_runs (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                campaign_id TEXT NOT NULL,
                username TEXT NOT NULL,
                score INTEGER NOT NULL,
                hints_used INTEGER NOT NULL,
                evidence_count INTEGER NOT NULL,
                completed_at INTEGER NOT NULL
            )
            """;

    private static final String UPSERT_ACTIVE_SESSION_SQL = """
            INSERT INTO active_session (
                id, username, campaign_id, score, hints_used, current_checkpoint,
                completed_checkpoints, unlocked_checkpoints, discovered_clues,
                main_ending_unlocked, level_attempts, level_hint_level, level_hint_used,
                walk_x, walk_y, walk_facing, walk_distance, collected_notes, updated_at
            ) VALUES (1, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            ON CONFLICT(id) DO UPDATE SET
                username = excluded.username,
                campaign_id = excluded.campaign_id,
                score = excluded.score,
                hints_used = excluded.hints_used,
                current_checkpoint = excluded.current_checkpoint,
                completed_checkpoints = excluded.completed_checkpoints,
                unlocked_checkpoints = excluded.unlocked_checkpoints,
                discovered_clues = excluded.discovered_clues,
                main_ending_unlocked = excluded.main_ending_unlocked,
                level_attempts = excluded.level_attempts,
                level_hint_level = excluded.level_hint_level,
                level_hint_used = excluded.level_hint_used,
                walk_x = excluded.walk_x,
                walk_y = excluded.walk_y,
                walk_facing = excluded.walk_facing,
                walk_distance = excluded.walk_distance,
                collected_notes = excluded.collected_notes,
                updated_at = excluded.updated_at
            """;

    private final Path dbPath;

    public SessionDatabase() {
        this(Paths.get(System.getProperty("user.home"), ".cipherquest", "byteforge.db"));
    }

    public SessionDatabase(Path dbPath) {
        this.dbPath = Objects.requireNonNull(dbPath, "dbPath cannot be null");
    }

    public Path dbPath() {
        return dbPath;
    }

    public boolean hasActiveSession() {
        return loadActiveSession().isPresent();
    }

    public void saveActiveSession(SessionSnapshot snapshot) {
        Objects.requireNonNull(snapshot, "snapshot cannot be null");
        ensureParentDirectory();
        try (Connection conn = openConnection()) {
            ensureSchema(conn);
            try (PreparedStatement ps = conn.prepareStatement(UPSERT_ACTIVE_SESSION_SQL)) {
                ps.setString(1, snapshot.username());
                ps.setString(2, snapshot.campaignId());
                ps.setInt(3, snapshot.score());
                ps.setInt(4, snapshot.hintsUsed());
                ps.setInt(5, snapshot.currentCheckpoint());
                ps.setString(6, joinInts(snapshot.completedCheckpoints()));
                ps.setString(7, joinInts(snapshot.unlockedCheckpoints()));
                ps.setString(8, joinStrings(snapshot.discoveredClueIds()));
                ps.setInt(9, snapshot.mainEndingUnlocked() ? 1 : 0);
                ps.setInt(10, snapshot.levelAttempts());
                ps.setInt(11, snapshot.levelHintLevel());
                ps.setInt(12, snapshot.levelHintUsed() ? 1 : 0);
                ps.setDouble(13, snapshot.walkX());
                ps.setDouble(14, snapshot.walkY());
                ps.setString(15, snapshot.walkFacing().name());
                ps.setDouble(16, snapshot.walkDistance());
                ps.setString(17, joinStrings(snapshot.collectedNoteIds()));
                ps.setLong(18, snapshot.updatedAtMillis());
                ps.executeUpdate();
            }
        } catch (SQLException e) {
            throw new StorageException("Failed to save active session snapshot", e);
        }
    }

    public Optional<SessionSnapshot> loadActiveSession() {
        if (Files.notExists(dbPath)) {
            return Optional.empty();
        }
        String sql = """
                SELECT username, campaign_id, score, hints_used, current_checkpoint,
                       completed_checkpoints, unlocked_checkpoints, discovered_clues,
                       main_ending_unlocked, level_attempts, level_hint_level, level_hint_used,
                       walk_x, walk_y, walk_facing, walk_distance, collected_notes, updated_at
                FROM active_session
                WHERE id = 1
                """;
        SQLiteConfig readOnly = new SQLiteConfig();
        readOnly.setReadOnly(true);
        try (Connection conn = DriverManager.getConnection(databaseUrl(), readOnly.toProperties());
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (!rs.next()) {
                return Optional.empty();
            }
            return Optional.of(new SessionSnapshot(
                    rs.getString("username"),
                    rs.getString("campaign_id"),
                    rs.getInt("score"),
                    rs.getInt("hints_used"),
                    rs.getInt("current_checkpoint"),
                    parseInts(rs.getString("completed_checkpoints")),
                    parseInts(rs.getString("unlocked_checkpoints")),
                    parseStrings(rs.getString("discovered_clues")),
                    rs.getInt("main_ending_unlocked") != 0,
                    rs.getInt("level_attempts"),
                    rs.getInt("level_hint_level"),
                    rs.getInt("level_hint_used") != 0,
                    rs.getDouble("walk_x"),
                    rs.getDouble("walk_y"),
                    parseFacing(rs.getString("walk_facing")),
                    rs.getDouble("walk_distance"),
                    new LinkedHashSet<>(parseStrings(rs.getString("collected_notes"))),
                    rs.getLong("updated_at")
            ));
        } catch (SQLException e) {
            throw new StorageException("Failed to read active session snapshot", e);
        }
    }

    public void clearActiveSession() {
        if (!Files.isRegularFile(dbPath)) {
            return;
        }
        try (Connection conn = openConnection()) {
            ensureSchema(conn);
            deleteActiveSession(conn);
        } catch (SQLException e) {
            throw new StorageException("Failed to clear active session", e);
        }
    }

    public void finishActiveSession(CompletedRun run) {
        Objects.requireNonNull(run, "run cannot be null");
        try (Connection conn = openConnection()) {
            conn.setAutoCommit(false);
            try {
                if (deleteActiveSession(conn) != 0) {
                    insertCompletedRun(conn, run);
                }
                conn.commit();
            } catch (SQLException failure) {
                try {
                    conn.rollback();
                } catch (SQLException rollbackFailure) {
                    failure.addSuppressed(rollbackFailure);
                }
                throw failure;
            }
        } catch (SQLException e) {
            throw new StorageException("Failed to finish active session", e);
        }
    }

    private static int deleteActiveSession(Connection conn) throws SQLException {
        try (Statement stmt = conn.createStatement()) {
            return stmt.executeUpdate("DELETE FROM active_session WHERE id = 1");
        }
    }

    public void recordCompletedRun(CompletedRun run) {
        Objects.requireNonNull(run, "run cannot be null");
        ensureParentDirectory();
        try (Connection conn = openConnection()) {
            ensureSchema(conn);
            insertCompletedRun(conn, run);
        } catch (SQLException e) {
            throw new StorageException("Failed to record completed run", e);
        }
    }

    private static void insertCompletedRun(Connection conn, CompletedRun run) throws SQLException {
        String sql = """
                INSERT INTO completed_runs (campaign_id, username, score, hints_used, evidence_count, completed_at)
                VALUES (?, ?, ?, ?, ?, ?)
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, run.campaignId());
            ps.setString(2, run.username());
            ps.setInt(3, run.score());
            ps.setInt(4, run.hintsUsed());
            ps.setInt(5, run.evidenceCount());
            ps.setLong(6, run.completedAtMillis());
            ps.executeUpdate();
        }
    }

    public List<CompletedRun> listCompletedRuns() {
        if (!Files.isRegularFile(dbPath)) {
            return List.of();
        }
        String sql = """
                SELECT id, campaign_id, username, score, hints_used, evidence_count, completed_at
                FROM completed_runs
                ORDER BY completed_at DESC, id DESC
                """;
        List<CompletedRun> runs = new ArrayList<>();
        try (Connection conn = openConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                runs.add(new CompletedRun(
                        rs.getLong("id"),
                        rs.getString("campaign_id"),
                        rs.getString("username"),
                        rs.getInt("score"),
                        rs.getInt("hints_used"),
                        rs.getInt("evidence_count"),
                        rs.getLong("completed_at")
                ));
            }
            return List.copyOf(runs);
        } catch (SQLException e) {
            return List.of();
        }
    }

    public Set<String> completedCampaignIds() {
        if (!Files.isRegularFile(dbPath)) {
            return Set.of();
        }
        Set<String> ids = new LinkedHashSet<>();
        try (Connection conn = openConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT DISTINCT campaign_id FROM completed_runs")) {
            while (rs.next()) {
                String id = rs.getString("campaign_id");
                if (id != null && !id.isBlank()) {
                    ids.add(id.trim());
                }
            }
            return Set.copyOf(ids);
        } catch (SQLException e) {
            return Set.of();
        }
    }

    private Connection openConnection() throws SQLException {
        return DriverManager.getConnection(databaseUrl());
    }

    private String databaseUrl() {
        return "jdbc:sqlite:" + dbPath.toAbsolutePath();
    }

    private void ensureParentDirectory() {
        Path parent = dbPath.toAbsolutePath().getParent();
        if (parent != null) {
            try {
                Files.createDirectories(parent);
            } catch (IOException e) {
                throw new StorageException("Cannot create database directory: " + parent, e);
            }
        }
    }

    public static final class StorageException extends IllegalStateException {
        private StorageException(String message, Throwable cause) {
            super(message, cause);
        }
    }

    private void ensureSchema(Connection conn) throws SQLException {
        try (Statement stmt = conn.createStatement()) {
            stmt.execute(CREATE_ACTIVE_SESSION_SQL);
            stmt.execute(CREATE_COMPLETED_RUNS_SQL);
        }
    }

    private static String joinInts(Set<Integer> values) {
        return values.stream().sorted().map(String::valueOf).collect(Collectors.joining(","));
    }

    private static Set<Integer> parseInts(String raw) {
        Set<Integer> result = new LinkedHashSet<>();
        if (raw == null || raw.isBlank()) {
            return result;
        }
        for (String part : raw.split(",")) {
            String trimmed = part.trim();
            if (!trimmed.isEmpty()) {
                try {
                    result.add(Integer.parseInt(trimmed));
                } catch (NumberFormatException ignored) {
                }
            }
        }
        return result;
    }

    private static String joinStrings(Iterable<String> values) {
        List<String> list = new ArrayList<>();
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                list.add(value.trim());
            }
        }
        return String.join("\n", list);
    }

    private static List<String> parseStrings(String raw) {
        List<String> result = new ArrayList<>();
        if (raw == null || raw.isBlank()) {
            return result;
        }
        for (String line : raw.split("\\R")) {
            String trimmed = line.trim();
            if (!trimmed.isEmpty()) {
                result.add(trimmed);
            }
        }
        return result;
    }

    private static ArchiveWalk.Facing parseFacing(String raw) {
        if (raw == null || raw.isBlank()) {
            return ArchiveWalk.Facing.SOUTH;
        }
        try {
            return ArchiveWalk.Facing.valueOf(raw.trim());
        } catch (IllegalArgumentException e) {
            return ArchiveWalk.Facing.SOUTH;
        }
    }
}
