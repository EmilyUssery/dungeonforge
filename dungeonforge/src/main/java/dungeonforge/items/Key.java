package dungeonforge.items;

/** A key. It is a leaf like any other; the only thing special about it is which lock it fits. */
public class Key implements Item {
    private final String name;
    private final String opens;

    public Key(String name, String opens) {
        this.name = name;
        this.opens = opens;
    }

    @Override public String getName()   { return name; }
    @Override public double getWeight() { return 0.1; }
    @Override public int getValue()     { return 0; }

    /** The id of the lock this key fits. A LockedChest compares it with its own. */
    public String opens() { return opens; }

    @Override
    public String describe() { return name + " (0.1kg)"; }
}
