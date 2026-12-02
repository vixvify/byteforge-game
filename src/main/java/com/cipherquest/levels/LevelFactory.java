package com.cipherquest.levels;

import com.cipherquest.campaign.CampaignSet;

public interface LevelFactory {

    Level createLevel(int checkpointId);

    default Level createLevel(int checkpointId, CampaignSet campaign) {
        return createLevel(checkpointId);
    }

    int getTotalCheckpoints();
}
