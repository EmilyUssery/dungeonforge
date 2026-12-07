package dungeonforge.items;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;

/**
 * A protection proxy. It stands where a Chest would stand, it answers the same questions an
 * Item answers, and it decides whether the question reaches the real chest.
 *
 * Compare it with the two wrappers you have already built. WeaponDecorator has the same
 * interface as what it wraps and ADDS behaviour. LegacyBestiaryAdapter wraps something and
 * CHANGES its interface. This class has the same interface and adds nothing and changes
 * nothing: it CONTROLS ACCESS. The structure is the decorator's. The intent is not.
 *
 * Nothing that walks a room knows this class exists. CompositeIterator asks children() and
 * gets an empty iterator while the lock is shut, so "take" cannot find what is inside,
 * and neither can anything else written against Item.
 *
 * There is deliberately no getSubject(). A proxy that hands out the real object is a proxy
 * in name only.
 */
public final class LockedChest implements Item {

    private final Chest subject;
    private final String lockId;
    private boolean locked = true;

    public LockedChest(Chest subject, String lockId) {
        if (subject == null) throw new IllegalArgumentException("a lock needs something to guard");
        this.subject = subject;
        this.lockId = lockId;
    }

    public boolean isLocked() { return locked; }

    /** Opens the lock if the key fits it. Returns whether the chest is open afterwards. */
    public boolean unlock(Key key) {
        if (key != null && lockId.equals(key.opens())) locked = false;
        return !locked;
    }

    // ---- Item: every answer is the real chest's, or a refusal --------------------------------

    @Override public String getName() { return subject.getName(); }

    /** A lock does not make a chest lighter. Weight is not guarded, and D3 asks what that leaks. */
    @Override public double getWeight() { return subject.getWeight(); }

    /** You cannot appraise what you cannot see. */
    @Override public int getValue() { return locked ? 0 : subject.getValue(); }

    @Override
    public Iterator<Item> children() {
        return locked ? Collections.emptyIterator() : subject.children();
    }

    @Override
    public String describe() {
        if (!locked) return subject.describe();
        return subject.getName() + " (locked, " + String.format("%.1f", getWeight()) + "kg)";
    }

    /**
     * For undo. Returns an action that puts the lock and the contents back the way they are
     * right now. The caller gets a way to restore the chest and never gets the chest.
     */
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
