package dungeonforge.damage;

/** WEEK 14 -- a blow from a distance lands softer. Melee passes through untouched. */
public class RangedPenaltyStep implements DamageStep {

    public static final double RANGED_FACTOR = 0.8;

    @Override
    public int apply(Hit hit, int amount) {
        return hit.isRanged() ? (int) Math.round(amount * RANGED_FACTOR) : amount;
    }
}
