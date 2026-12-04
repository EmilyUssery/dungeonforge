package dungeonforge.damage;

/** WEEK 14 -- a blow that lands costs at least one. This is an invariant, so it runs last. */
public class MinimumDamageStep implements DamageStep {

    @Override
    public int apply(Hit hit, int amount) {
        return Math.max(1, amount);
    }
}
