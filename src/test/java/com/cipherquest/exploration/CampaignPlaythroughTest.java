package com.cipherquest.exploration;

import com.cipherquest.campaign.CampaignSet;
import com.cipherquest.core.AnswerResult;
import com.cipherquest.core.GameEngine;
import com.cipherquest.core.ProgressSaveManager;
import com.cipherquest.levels.ChallengeDefinition;
import com.cipherquest.levels.caesar.CaesarLevel;
import com.cipherquest.levels.database.DatabaseLevel;
import com.cipherquest.levels.linux.LinuxLevel;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.*;

class CampaignPlaythroughTest {
    @TempDir
    Path tempDir;

    @ParameterizedTest
    @CsvSource({
            "original, QUEST, /opt/security/breach.bin, Arin, E001, symbol, 101, L002, A003, Prime Core, L005, Treasure, Memory Archive, -1",
            "solar, BRASS, /srv/solar/relay.bin, Lyra, E002, compass, 105, L002, A001, Solar Core, L002, Energy Core, Prime Core, 1",
            "lunar, ORBIT, /var/lib/observatory/beacon.bin, Kael, E003, eclipse, 106, L005, A007, Moon Relic, L002, Relic, Moon Relic, 2",
            "signal, PULSE, /usr/local/lib/radio/sync.bin, Voss, E004, uplink, 107, L003, A010, Vault Sentinel Core, L005, Guardian, Vault Sentinel Core, 3",
            "forge, ALLOY, /home/agent/.workshop/calibrate.bin, Mira, E005, fracture, 108, L004, A016, Cracked Conduit, L004, Tool, Forge Driver, 0"
    })
    void eachCampaignKeepsItsPuzzlesRewardsAndSaveTogether(
            String id, String passkey, String binary, String explorer, String explorerId, String keyword,
            String logId, String rankedRoom, String topArtifactId, String testedArtifact, String lastRoom,
            String lastType, String prize, int circuitRotation) {
        CampaignSet campaign = CampaignSet.fromId(id);
        assertEquals(id, campaign.id());
        var map = ArchiveMap.load(campaign);
        var engine = GameEngine.getInstance();
        var previousSaveManager = engine.getSaveManager();
        var saveManager = new ProgressSaveManager(tempDir.resolve(id + ".properties"));
        engine.setSaveManager(saveManager);
        try {
            engine.startNewGame("Agent", campaign);
            var passkeyLevel = (CaesarLevel) engine.getCurrentLevel();
            String decoded = passkeyLevel.getCiphertext().chars()
                    .map(letter -> 'A' + Math.floorMod(letter - 'A' - passkeyLevel.getShift(), 26))
                    .collect(StringBuilder::new, StringBuilder::appendCodePoint, StringBuilder::append).toString();
            assertEquals(passkey, decoded);
            String passkeyReward = verifyActivity(map, 1, circuitRotation).text();
            assertTrue(passkeyReward.contains(Integer.toString(passkeyLevel.getShift())));
            if (campaign != CampaignSet.ORIGINAL) {
                assertFalse(engine.submitAnswer("QUEST").isCorrect());
            }
            assertTrue(engine.submitAnswer(passkey).isCorrect());

            assertTrue(engine.selectCheckpoint(2));
            var terminal = ((LinuxLevel) engine.getCurrentLevel()).getTerminal();
            String searchRoot = campaign == CampaignSet.ORIGINAL ? "/opt" : binary.substring(0, binary.lastIndexOf('/'));
            assertTrue(verifyActivity(map, 2, circuitRotation).text().contains(searchRoot));
            assertTrue(terminal.execute("find " + searchRoot + " -name '*.bin'").contains(binary));
            if (campaign != CampaignSet.ORIGINAL) {
                assertFalse(engine.submitAnswer("/opt/security/breach.bin").isCorrect());
            }
            assertTrue(engine.submitAnswer(binary).isCorrect());
            assertTrue(engine.selectCheckpoint(3));
            assertTrue(engine.saveProgress());
            engine.startNewGame("Agent");
            assertTrue(engine.loadSavedGame());
            assertSame(campaign, engine.getCampaign());
            assertEquals(3, engine.getCurrentCheckpoint());

            List<String> expected = List.of(explorerId, logId, topArtifactId, testedArtifact, prize);
            for (int checkpoint = 3; checkpoint <= 7; checkpoint++) {
                assertTrue(engine.selectCheckpoint(checkpoint));
                var level = (DatabaseLevel) engine.getCurrentLevel();
                String reward = verifyActivity(map, checkpoint, circuitRotation).text();
                List<String> tokens = switch (checkpoint) {
                    case 3 -> List.of(explorer);
                    case 4 -> List.of(explorerId, keyword);
                    case 5 -> List.of(rankedRoom);
                    case 6 -> List.of(testedArtifact);
                    case 7 -> List.of(lastRoom, lastType);
                    default -> throw new AssertionError(checkpoint);
                };
                assertTrue(tokens.stream().allMatch(reward::contains), reward);
                if (campaign != CampaignSet.ORIGINAL) {
                    String originalAnswer = ChallengeDefinition.load(checkpoint).required("expected_query");
                    assertFalse(engine.submitAnswer(originalAnswer).isCorrect());
                }
                AnswerResult result = engine.submitAnswer(level.getExpectedQuery());
                assertTrue(result.isCorrect(), result.getMessage());
                assertTrue(level.getHints().get(2).startsWith("ระดับ 3 (เจาะจง): "));
                assertEquals(expected.get(checkpoint - 3), level.getLastQueryResult().getRows().getFirst().getFirst());
                assertTrue(engine.getPlayer().getClueArchive().findDiscoveredMainClue(checkpoint).isPresent());
            }
            assertEquals(7, IntStream.rangeClosed(1, 7)
                    .mapToObj(cp -> activityKind(map, cp))
                    .collect(java.util.stream.Collectors.toSet()).size(),
                    "Expected 7 distinct minigame types in campaign " + id);
            assertTrue(engine.isMainEndingUnlocked());
        } finally {
            engine.setSaveManager(previousSaveManager);
            engine.startNewGame();
        }
    }

    @Test
    void randomCampaignDoesNotRepeatConsecutivelyAndCoversAllSets() {
        Path bagFile = tempDir.resolve("campaign-bag.properties");
        Set<String> firstBatch = new HashSet<>();
        CampaignSet previous = null;
        for (int i = 0; i < 20; i++) {
            CampaignSet picked = CampaignSet.random(bagFile);
            assertNotNull(picked);
            if (previous != null) {
                assertNotSame(previous, picked, "CampaignSet.random() repeated consecutively at iteration " + i);
            }
            if (i < 5) {
                firstBatch.add(picked.id());
            }
            previous = picked;
        }
        assertTrue(Files.isRegularFile(bagFile));
        assertEquals(Set.of("original", "solar", "lunar", "signal", "forge"), firstBatch);
    }

    private static String activityKind(ArchiveMap map, int checkpoint) {
        FieldActivity activity = map.fieldNotes().stream()
                .filter(note -> note.checkpoint() == checkpoint && !(note.activity() instanceof FieldActivity.Source))
                .findFirst().orElseThrow().activity();
        return switch (activity) {
            case FieldActivity.RecordDesk ignored -> "DESK";
            case FieldActivity.Signal ignored -> "SIGNAL";
            case FieldActivity.Circuit ignored -> "CIRCUIT";
            case FieldActivity.DialLock ignored -> "DIAL";
            case FieldActivity.Workshop workshop -> workshop.layout().begin().kind().name();
            case FieldActivity.Source ignored -> throw new AssertionError();
        };
    }

    private static FieldNote verifyActivity(ArchiveMap map, int checkpoint, int circuitRotation) {
        var notes = map.fieldNotes().stream().filter(note -> note.checkpoint() == checkpoint).toList();
        assertEquals(3, notes.size());
        assertEquals(2, notes.stream().filter(note -> note.activity() instanceof FieldActivity.Source).count());
        assertTrue(notes.stream().allMatch(note -> !note.text().isBlank() && !note.usage().isBlank()));
        FieldNote reward = notes.stream().filter(note -> !(note.activity() instanceof FieldActivity.Source))
                .findFirst().orElseThrow();
        switch (reward.activity()) {
            case FieldActivity.RecordDesk desk -> assertTrue(desk.solvedBy(new FieldActivity.Attempt.Records(desk.target())));
            case FieldActivity.Signal signal -> assertTrue(signal.solvedBy(new FieldActivity.Attempt.Tune(signal.frequency(), signal.phase())));
            case FieldActivity.DialLock lock -> assertTrue(lock.solvedBy(new FieldActivity.Attempt.Code(lock.code())));
            case FieldActivity.Circuit circuit -> {
                List<Integer> original = List.of(0, 3, 2, 0, 1, 2, 1, 2, 0, 0, 0, 2, 0, 0, 0, 0);
                var turns = IntStream.range(0, original.size()).map(i -> circuitRotation < 0
                        ? original.get(i) : Math.floorMod(original.get(i) - circuitRotation - i, 4)).boxed().toList();
                assertTrue(circuit.solvedBy(new FieldActivity.Attempt.Wire(turns)));
            }
            case FieldActivity.Workshop workshop -> verifyWorkshop(map, checkpoint, workshop.layout());
            case FieldActivity.Source ignored -> fail("Missing activity for checkpoint " + checkpoint);
        }
        return reward;
    }

    private static void verifyWorkshop(ArchiveMap map, int checkpoint, RoomWorkshop.Layout layout) {
        RoomWorkshop workshop = layout.begin();
        switch (layout) {
            case RoomWorkshop.Layout.Switches switches ->
                    switches.sequence().forEach(switchDevice -> assertTrue(workshop.use(switchDevice.tile())));
            case RoomWorkshop.Layout.LoadingDock ignored -> {
                int[][] pushes = {{13, 9, -1, 0}, {12, 9, 0, -1}, {16, 9, 0, -1},
                        {18, 9, 0, 1}, {18, 10, 0, 1}, {18, 11, 1, 0}};
                for (int[] push : pushes) {
                    assertTrue(workshop.push(new RoomWorkshop.Tile(push[0], push[1]), push[2], push[3],
                            tile -> map.isWalkable(tile.x(), tile.y(), gate -> gate <= checkpoint)));
                }
            }
            case RoomWorkshop.Layout.MemoryPath path -> {
                workshop.tick(2.0 + path.sequence().size() * (path.flashSeconds() + 0.3), new RoomWorkshop.Tile(0, 0));
                for (var pad : path.sequence()) {
                    workshop.tick(0.1, pad.tile());
                }
            }
        }
        assertTrue(workshop.solved());
    }
}
