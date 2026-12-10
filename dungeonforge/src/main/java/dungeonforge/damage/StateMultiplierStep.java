package dungeonforge.damage;

/** An enraged monster hits harder and a fleeing one hits softer. The state says by how much. */
public final class StateMultiplierStep implements DamageStep {
    @Override
    public int apply(Hit hit, int amount) {
        return (int) Math.round(amount * hit.attacker().getState().damageMultiplier());
    }
}
