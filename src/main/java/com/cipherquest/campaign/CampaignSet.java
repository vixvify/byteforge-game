package com.cipherquest.campaign;

import com.cipherquest.util.ResourceLoader;

import java.util.Arrays;
import java.util.List;
import java.util.Properties;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

public final class CampaignSet {
    private static final String DIRECTORY = "/data/campaigns/";
    private static final List<CampaignSet> SETS = Arrays.stream(ResourceLoader
                    .loadProperties(DIRECTORY + "catalog.properties").getProperty("sets").split(","))
            .map(String::trim)
            .map(CampaignSet::new)
            .toList();

    public static final CampaignSet ORIGINAL = SETS.stream().filter(set -> set.id.equals("original"))
            .findFirst().orElseThrow();
    private final String id;
    private final Properties content;

    private CampaignSet(String id) {
        this.id = id;
        this.content = ResourceLoader.loadProperties(DIRECTORY + id + "/campaign.properties");
    }

    public static List<CampaignSet> all() {
        return SETS;
    }

    public static CampaignSet random() {
        return SETS.get(ThreadLocalRandom.current().nextInt(SETS.size()));
    }

    public static CampaignSet randomExcluding(Set<String> excludedIds) {
        if (excludedIds == null || excludedIds.isEmpty()) {
            return random();
        }
        List<CampaignSet> candidates = SETS.stream()
                .filter(set -> !excludedIds.contains(set.id))
                .toList();
        List<CampaignSet> pool = candidates.isEmpty() ? SETS : candidates;
        return pool.get(ThreadLocalRandom.current().nextInt(pool.size()));
    }

    public static CampaignSet fromId(String id) {
        for (CampaignSet set : SETS) {
            if (set.id.equals(id)) {
                return set;
            }
        }
        return ORIGINAL;
    }

    public String id() {
        return id;
    }

    public String databaseSeed() {
        String file = content.getProperty("database.seed", "");
        return file.isBlank() ? "" : ResourceLoader.loadString(DIRECTORY + id + "/" + file);
    }

    public Properties properties(String prefix) {
        Properties section = new Properties();
        for (String key : content.stringPropertyNames()) {
            if (key.startsWith(prefix)) {
                section.setProperty(key.substring(prefix.length()), content.getProperty(key));
            }
        }
        return section;
    }
}
