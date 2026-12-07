package dungeonforge.damage;

/** A hit that lands always costs at least one point. This step belongs last, and D2 asks why. */
public final class MinimumDamageStep implements DamageStep {
    @Override
    public int apply(Hit hit, int amount) {
        return Math.max(1, amount);
    }
}
