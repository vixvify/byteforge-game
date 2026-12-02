package com.cipherquest.levels;

import com.cipherquest.campaign.CampaignSet;
import com.cipherquest.util.ResourceLoader;

import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

public final class ChallengeDefinition {
    private final Properties values;
    private final String path;

    private ChallengeDefinition(String name, Properties overrides) {
        this.path = "/data/challenges/" + name + ".properties";
        this.values = ResourceLoader.loadProperties(path);
        this.values.putAll(overrides);
    }

    public static ChallengeDefinition load(int checkpoint) {
        return load(checkpoint, CampaignSet.ORIGINAL);
    }

    public static ChallengeDefinition load(int checkpoint, CampaignSet campaign) {
        return new ChallengeDefinition("checkpoint-" + checkpoint, campaign.properties("mission." + checkpoint + "."));
    }

    public static ChallengeDefinition loadDefaultDatabase() {
        return new ChallengeDefinition("database-default", new Properties());
    }

    public String required(String key) {
        String value = optional(key);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException("Missing challenge field " + key + " in " + path);
        }
        return value;
    }

    public String optional(String key) {
        return values.getProperty(key);
    }

    public List<String> list(String key) {
        List<String> entries = new ArrayList<>();
        for (int index = 1; values.containsKey(key + "." + index); index++) {
            entries.add(required(key + "." + index));
        }
        return List.copyOf(entries);
    }
}
