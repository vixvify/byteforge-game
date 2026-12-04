package com.cipherquest.campaign;

import com.cipherquest.util.ResourceLoader;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Deque;
import java.util.List;
import java.util.Properties;
import java.util.concurrent.ThreadLocalRandom;

public final class CampaignSet {
    private static final String DIRECTORY = "/data/campaigns/";
    private static final List<CampaignSet> SETS = Arrays.stream(ResourceLoader
                    .loadProperties(DIRECTORY + "catalog.properties").getProperty("sets").split(","))
            .map(String::trim)
            .map(CampaignSet::new)
            .toList();
    private static final Deque<CampaignSet> BAG = new ArrayDeque<>();
    private static CampaignSet lastPicked;

    public static final CampaignSet ORIGINAL = SETS.stream().filter(set -> set.id.equals("original"))
            .findFirst().orElseThrow();
    private final String id;
    private final Properties content;

    private CampaignSet(String id) {
        this.id = id;
        this.content = ResourceLoader.loadProperties(DIRECTORY + id + "/campaign.properties");
    }

    public static synchronized CampaignSet random() {
        if (BAG.isEmpty()) {
            List<CampaignSet> batch = new ArrayList<>(SETS);
            Collections.shuffle(batch, ThreadLocalRandom.current());
            if (batch.size() > 1 && batch.getFirst() == lastPicked) {
                Collections.swap(batch, 0, 1);
            }
            BAG.addAll(batch);
        }
        lastPicked = BAG.removeFirst();
        return lastPicked;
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
