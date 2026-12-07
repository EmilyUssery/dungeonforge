package dungeonforge.damage;

/** A blow from across the room lands at four fifths strength. Melee passes through untouched. */
public final class RangedPenaltyStep implements DamageStep {
    public static final double RANGED_FACTOR = 0.8;

    @Override
    public int apply(Hit hit, int amount) {
        return hit.isRanged() ? (int) Math.round(amount * RANGED_FACTOR) : amount;
    }
}
