package com.cipherquest.exploration;

import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.IntPredicate;
import java.util.stream.Collectors;

public final class ArchiveWalk {
    private static final double SPEED = 4.4;
    private static final double RADIUS = 0.23;
    private static final double REACH = 1.12;

    private final ArchiveMap map;
    private final Set<String> collectedNotes = new HashSet<>();
    private double x;
    private double y;
    private double distance;
    private Facing facing = Facing.SOUTH;
    private FieldNote workshopNote;
    private RoomWorkshop workshop;

    public ArchiveWalk(ArchiveMap map) {
        this.map = map;
        x = map.spawn().x();
        y = map.spawn().y();
    }

    public ArchiveMap map() {
        return map;
    }

    public ArchiveMap.Position position() {
        return new ArchiveMap.Position(x, y);
    }

    public Facing facing() {
        return facing;
    }

    public double distanceWalked() {
        return distance;
    }

    public void move(int horizontal, int vertical, double seconds, IntPredicate isUnlocked) {
        double directionLength = Math.hypot(horizontal, vertical);
        if (directionLength == 0 || seconds <= 0) {
            return;
        }
        facing = horizontal == 0 ? (vertical < 0 ? Facing.NORTH : Facing.SOUTH)
                : (horizontal < 0 ? Facing.WEST : Facing.EAST);
        double step = SPEED * Math.min(seconds, 0.05) / directionLength;
        double beforeX = x;
        double beforeY = y;
        if (horizontal != 0 && moveClear(x + horizontal * step, y, horizontal, 0, vertical == 0, isUnlocked)) {
            x += horizontal * step;
        }
        if (vertical != 0 && moveClear(x, y + vertical * step, 0, vertical, horizontal == 0, isUnlocked)) {
            y += vertical * step;
        }
        distance += Math.hypot(x - beforeX, y - beforeY);
    }

    public Optional<ArchiveMap.Station> nearbyStation() {
        ArchiveMap.Station closest = null;
        double nearest = REACH;
        for (ArchiveMap.Station station : map.stations()) {
            double range = Math.hypot(x - station.column() - 0.5, y - station.row() - 0.5);
            if (range < nearest) {
                closest = station;
                nearest = range;
            }
        }
        return Optional.ofNullable(closest);
    }

    public boolean hasRecoveredClue(int checkpoint) {
        return collectedNotes(checkpoint).stream().anyMatch(note -> !(note.activity() instanceof FieldActivity.Source));
    }

    public int collectedEvidenceCount() {
        return collectedNotes.size();
    }

    public Set<String> collectedNoteIds() {
        return Set.copyOf(collectedNotes);
    }

    public void restore(double savedX, double savedY, Facing savedFacing, double savedDistance,
                        Set<String> noteIds, IntPredicate isUnlocked) {
        leaveWorkshop();
        collectedNotes.clear();
        if (noteIds != null && !noteIds.isEmpty()) {
            Set<String> validIds = map.fieldNotes().stream().map(FieldNote::id).collect(Collectors.toSet());
            for (String id : noteIds) {
                if (id != null && validIds.contains(id)) {
                    collectedNotes.add(id);
                }
            }
        }
        facing = savedFacing == null ? Facing.SOUTH : savedFacing;
        distance = Double.isFinite(savedDistance) ? Math.max(0.0, savedDistance) : 0.0;
        IntPredicate gateCheck = isUnlocked == null ? checkpoint -> checkpoint == 1 : isUnlocked;
        if (Double.isFinite(savedX) && Double.isFinite(savedY)
                && savedX >= 0 && savedX < map.width()
                && savedY >= 0 && savedY < map.height()
                && moveClear(savedX, savedY, 0, 0, false, gateCheck)) {
            x = savedX;
            y = savedY;
        } else {
            x = map.spawn().x();
            y = map.spawn().y();
        }
    }

    public List<FieldNote> uncollectedNotes(int checkpoint) {
        return notes(checkpoint, false);
    }

    public List<FieldNote> collectedNotes(int checkpoint) {
        return notes(checkpoint, true);
    }

    public Optional<FieldNote> nearbyNote(int checkpoint) {
        return uncollectedNotes(checkpoint).stream()
                .filter(note -> distanceTo(note.position()) < REACH)
                .min(Comparator.comparingDouble(note -> distanceTo(note.position())));
    }

    public Optional<FieldNote> completeNote(int checkpoint, FieldNote target, FieldActivity.Attempt attempt) {
        Optional<FieldNote> note = nearbyNote(checkpoint)
                .filter(target::equals)
                .filter(nearby -> nearby.activity().solvedBy(attempt));
        note.ifPresent(found -> collectedNotes.add(found.id()));
        return note;
    }

    public Optional<RoomWorkshop> workshop() {
        return Optional.ofNullable(workshop);
    }

    public boolean startWorkshop(int checkpoint, FieldNote target) {
        if (workshop != null || !(target.activity() instanceof FieldActivity.Workshop activity)
                || nearbyNote(checkpoint).filter(target::equals).isEmpty()) {
            return false;
        }
        workshopNote = target;
        workshop = activity.layout().begin();
        return true;
    }

    public void resetWorkshop() {
        if (workshopNote != null && workshopNote.activity() instanceof FieldActivity.Workshop activity) {
            x = workshopNote.position().x();
            y = workshopNote.position().y();
            workshop = activity.layout().begin();
        }
    }

    public void leaveWorkshop() {
        workshop = null;
        workshopNote = null;
    }

    public boolean useWorkshopSwitch() {
        return workshop != null && workshop.nearbySwitch(position())
                .map(marker -> workshop.use(marker.tile())).orElse(false);
    }

    public Optional<FieldNote> updateWorkshop(double seconds) {
        if (workshop == null) {
            return Optional.empty();
        }
        workshop.tick(seconds, RoomWorkshop.Tile.under(position()));
        if (!workshop.solved()) {
            return Optional.empty();
        }
        FieldNote reward = workshopNote;
        collectedNotes.add(reward.id());
        leaveWorkshop();
        return Optional.of(reward);
    }

    private List<FieldNote> notes(int checkpoint, boolean collected) {
        return map.fieldNotes().stream()
                .filter(note -> note.checkpoint() == checkpoint && collectedNotes.contains(note.id()) == collected)
                .toList();
    }

    private double distanceTo(ArchiveMap.Position target) {
        return Math.hypot(x - target.x(), y - target.y());
    }

    private boolean moveClear(double nextX, double nextY, int horizontal, int vertical, boolean canPush,
                              IntPredicate isUnlocked) {
        int left = (int) Math.floor(nextX - RADIUS);
        int right = (int) Math.floor(nextX + RADIUS);
        int top = (int) Math.floor(nextY - RADIUS);
        int bottom = (int) Math.floor(nextY + RADIUS);
        if (!map.isWalkable(left, top, isUnlocked) || !map.isWalkable(right, top, isUnlocked)
                || !map.isWalkable(left, bottom, isUnlocked) || !map.isWalkable(right, bottom, isUnlocked)) {
            return false;
        }
        if (!(workshop instanceof RoomWorkshop.Cargo cargo)) {
            return true;
        }
        RoomWorkshop.Tile obstruction = null;
        for (int column = left; column <= right; column++) {
            for (int row = top; row <= bottom; row++) {
                RoomWorkshop.Tile tile = new RoomWorkshop.Tile(column, row);
                if (cargo.blocks(tile)) {
                    if (obstruction != null) {
                        return false;
                    }
                    obstruction = tile;
                }
            }
        }
        return obstruction == null || (canPush && cargo.push(obstruction, horizontal, vertical,
                tile -> map.isWalkable(tile.x(), tile.y(), isUnlocked)));
    }

    public enum Facing { NORTH, SOUTH, WEST, EAST }
}
