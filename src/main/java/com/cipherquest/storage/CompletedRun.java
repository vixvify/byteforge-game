package com.cipherquest.storage;

public record CompletedRun(
        long id,
        String campaignId,
        String username,
        int score,
        int hintsUsed,
        int evidenceCount,
        long completedAtMillis
) {
    public CompletedRun {
        campaignId = campaignId == null || campaignId.isBlank() ? "original" : campaignId.trim();
        username = username == null || username.isBlank() ? "Agent" : username.trim();
    }
}
