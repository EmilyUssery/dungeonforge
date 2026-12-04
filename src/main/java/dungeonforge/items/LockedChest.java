package dungeonforge.items;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;

/**
 * WEEK 14 -- PROTECTION PROXY. Stands in for a Chest and answers through the same Item
 * interface, but decides what a caller may see. While locked, children() is empty, so the
 * room walk, take, look and loot all see a closed box without any of them checking a lock.
 *
 * It never hands out the real chest or its list. TurnSnapshot gets a memento() instead: the
 * ability to put this proxy back the way it was, not access to what it guards.
 */
public class LockedChest implements Item {

    private final Chest subject;
    private final String lockId;
    private boolean locked = true;

    public LockedChest(Chest subject, String lockId) {
        if (subject == null) throw new IllegalArgumentException("A lock needs something to guard.");
        this.subject = subject;
        this.lockId = lockId;
    }

    public boolean isLocked() { return locked; }

    /** Opens the lock only for the key that fits. Returns whether the chest is now open. */
    public boolean unlock(Key key) {
        if (key != null && lockId.equals(key.opens())) {
            locked = false;
        }
        return !locked;
    }

    // ---- Item: some answers pass straight through, some are guarded ----

    @Override public String getName()   { return subject.getName(); }

    /** Not guarded, on purpose: you can feel how heavy a chest is without opening it. */
    @Override public double getWeight() { return subject.getWeight(); }

    @Override public int getValue()     { return locked ? 0 : subject.getValue(); }

    @Override
    public Iterator<Item> children() {
        return locked ? Collections.emptyIterator() : subject.children();
    }

    // isContainer() is inherited: the default asks children(), which is already guarded.

    @Override
    public String describe() {
        if (!locked) return subject.describe();
        return subject.getName() + " (locked, " + String.format("%.1f", getWeight()) + "kg)";
    }

    /** For undo: restores the lock state and the contents as they are right now. */
    public Runnable memento() {
        boolean wasLocked = locked;
        List<Item> held = new ArrayList<>(subject.getContents());
        return () -> {
            locked = wasLocked;
            subject.getContents().clear();
            subject.getContents().addAll(held);
        };
    }
}
