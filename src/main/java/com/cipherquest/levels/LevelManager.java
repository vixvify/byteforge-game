package com.cipherquest.levels;

import com.cipherquest.campaign.CampaignSet;
import com.cipherquest.levels.caesar.CaesarLevel;
import com.cipherquest.levels.database.DatabaseLevel;
import com.cipherquest.levels.linux.LinuxLevel;

public class LevelManager implements LevelFactory {

    private static final int TOTAL_CHECKPOINTS = 7;

    @Override
    public Level createLevel(int checkpointId) {
        return createLevel(checkpointId, CampaignSet.ORIGINAL);
    }

    @Override
    public Level createLevel(int checkpointId, CampaignSet campaign) {
        return switch (checkpointId) {
            case 1 -> new CaesarLevel(checkpointId, ChallengeDefinition.load(checkpointId, campaign));
            case 2 -> new LinuxLevel(checkpointId, ChallengeDefinition.load(checkpointId, campaign));
            case 3, 4, 5, 6, 7 -> new DatabaseLevel(checkpointId, campaign);
            default -> throw new IllegalArgumentException(
                    "Checkpoint id must be between 1 and " + TOTAL_CHECKPOINTS + ", got: " + checkpointId
            );
        };
    }

    @Override
    public int getTotalCheckpoints() {
        return TOTAL_CHECKPOINTS;
    }
}
