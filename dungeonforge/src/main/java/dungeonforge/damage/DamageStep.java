package dungeonforge.damage;

/**
 * One rule about damage. A step takes the amount so far and returns the amount after its rule.
 *
 * A step never decides whether the next step runs. That is the difference between this
 * pipeline and a classic Chain of Responsibility, where a handler either deals with the
 * request or passes it on: here every step sees every hit, in the order the pipeline lists.
 */
public interface DamageStep {

    int apply(Hit hit, int amount);

    /** A short name for traces and reports. Structure, not prose: tests compare these. */
    default String name() { return getClass().getSimpleName(); }
}
