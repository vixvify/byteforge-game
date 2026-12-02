package com.cipherquest.campaign;

import com.cipherquest.util.ResourceLoader;

import java.util.Properties;
import java.util.concurrent.ThreadLocalRandom;

public enum CampaignSet {
    ORIGINAL("original"),
    SOLAR("solar"),
    LUNAR("lunar"),
    SIGNAL("signal"),
    FORGE("forge");

    private final String id;
    private final Properties content;

    CampaignSet(String id) {
        this.id = id;
        this.content = id.equals("original") ? new Properties()
                : ResourceLoader.loadProperties(resourceDirectory() + "campaign.properties");
    }

    public static CampaignSet random() {
        CampaignSet[] sets = values();
        return sets[ThreadLocalRandom.current().nextInt(sets.length)];
    }

    public static CampaignSet fromId(String id) {
        for (CampaignSet set : values()) {
            if (set.id.equals(id)) {
                return set;
            }
        }
        return ORIGINAL;
    }

    public String id() {
        return id;
    }

    public String resourceDirectory() {
        return "/data/campaigns/" + id + "/";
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
