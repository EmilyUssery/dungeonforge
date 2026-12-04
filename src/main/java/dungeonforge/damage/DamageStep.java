package dungeonforge.damage;

/** WEEK 14 -- PIPELINE. One rule about what a blow is worth. */
public interface DamageStep {

    /** Takes the amount so far and returns the amount after this rule. */
    int apply(Hit hit, int amount);

    /** Short name for traces and reports. */
    default String name() { return getClass().getSimpleName(); }
}
