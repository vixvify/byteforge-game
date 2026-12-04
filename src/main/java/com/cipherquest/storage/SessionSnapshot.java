package com.cipherquest.storage;

import com.cipherquest.exploration.ArchiveWalk;

import java.util.List;
import java.util.Set;

public record SessionSnapshot(
        String username,
        String campaignId,
        int score,
        int hintsUsed,
        int currentCheckpoint,
        Set<Integer> completedCheckpoints,
        Set<Integer> unlockedCheckpoints,
        List<String> discoveredClueIds,
        boolean mainEndingUnlocked,
        int levelAttempts,
        int levelHintLevel,
        boolean levelHintUsed,
        double walkX,
        double walkY,
        ArchiveWalk.Facing walkFacing,
        double walkDistance,
        Set<String> collectedNoteIds,
        long updatedAtMillis
) {
    public SessionSnapshot {
        username = username == null || username.isBlank() ? "Agent" : username.trim();
        campaignId = campaignId == null || campaignId.isBlank() ? "original" : campaignId.trim();
        completedCheckpoints = completedCheckpoints == null ? Set.of() : Set.copyOf(completedCheckpoints);
        unlockedCheckpoints = unlockedCheckpoints == null ? Set.of(1) : Set.copyOf(unlockedCheckpoints);
        discoveredClueIds = discoveredClueIds == null ? List.of() : List.copyOf(discoveredClueIds);
        walkFacing = walkFacing == null ? ArchiveWalk.Facing.SOUTH : walkFacing;
        collectedNoteIds = collectedNoteIds == null ? Set.of() : Set.copyOf(collectedNoteIds);
    }
}
