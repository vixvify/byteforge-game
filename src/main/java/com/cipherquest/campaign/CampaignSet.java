package com.cipherquest.campaign;

import com.cipherquest.util.ResourceLoader;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Deque;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Properties;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;

public final class CampaignSet {
    private static final String DIRECTORY = "/data/campaigns/";
    private static final List<CampaignSet> SETS = Arrays.stream(ResourceLoader
                    .loadProperties(DIRECTORY + "catalog.properties").getProperty("sets").split(","))
            .map(String::trim)
            .map(CampaignSet::new)
            .toList();
    private static final Path DEFAULT_BAG_FILE = Paths.get(
            System.getProperty("user.home"), ".cipherquest", "campaign-bag.properties");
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

    public static List<CampaignSet> all() {
        return SETS;
    }

    public static synchronized CampaignSet random() {
        return random(DEFAULT_BAG_FILE);
    }

    public static synchronized CampaignSet random(Path stateFile) {
        Deque<CampaignSet> bag;
        CampaignSet last;
        if (stateFile != null) {
            bag = new ArrayDeque<>();
            last = null;
            if (Files.isRegularFile(stateFile)) {
                Properties saved = new Properties();
                try (InputStream in = Files.newInputStream(stateFile)) {
                    saved.load(in);
                    last = findById(saved.getProperty("last"));
                    bag = parseBag(saved.getProperty("bag", ""));
                } catch (IOException | IllegalArgumentException ignored) {
                }
            }
        } else {
            bag = new ArrayDeque<>(BAG);
            last = lastPicked;
        }
        if (bag.isEmpty()) {
            List<CampaignSet> batch = new ArrayList<>(SETS);
            Collections.shuffle(batch, ThreadLocalRandom.current());
            if (batch.size() > 1 && batch.getFirst() == last) {
                Collections.swap(batch, 0, 1);
            }
            bag.addAll(batch);
        }
        CampaignSet picked = bag.removeFirst();
        lastPicked = picked;
        BAG.clear();
        BAG.addAll(bag);
        if (stateFile != null) {
            saveBagState(stateFile, picked, bag);
        }
        return picked;
    }

    private static CampaignSet findById(String id) {
        if (id == null || id.isBlank()) {
            return null;
        }
        String trimmed = id.trim();
        for (CampaignSet set : SETS) {
            if (set.id.equals(trimmed)) {
                return set;
            }
        }
        return null;
    }

    private static Deque<CampaignSet> parseBag(String raw) {
        Set<CampaignSet> unique = new LinkedHashSet<>();
        if (raw != null && !raw.isBlank()) {
            for (String token : raw.split(",")) {
                CampaignSet set = findById(token);
                if (set != null) {
                    unique.add(set);
                }
            }
        }
        return new ArrayDeque<>(unique);
    }

    private static void saveBagState(Path stateFile, CampaignSet picked, Deque<CampaignSet> remaining) {
        Properties props = new Properties();
        props.setProperty("last", picked.id());
        props.setProperty("bag", remaining.stream().map(CampaignSet::id).collect(Collectors.joining(",")));
        try {
            Path parent = stateFile.toAbsolutePath().getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            try (OutputStream out = Files.newOutputStream(stateFile)) {
                props.store(out, "Byteforge campaign rotation");
            }
        } catch (IOException ignored) {
        }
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
