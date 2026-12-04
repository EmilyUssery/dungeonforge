package dungeonforge.items;

/** WEEK 14 -- a LEAF in the composite. It knows which lock it fits and nothing else. */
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

    /** The id of the lock this key fits. */
    public String opens() { return opens; }

    @Override
    public String describe() {
        return name + " (" + String.format("%.1f", getWeight()) + "kg)";
    }
}
