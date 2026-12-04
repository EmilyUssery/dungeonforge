package dungeonforge.damage;

/** WEEK 14 -- the monster's state scales the blow (enraged hits harder, fleeing hits softer). */
public class StateMultiplierStep implements DamageStep {

    @Override
    public int apply(Hit hit, int amount) {
        return (int) Math.round(amount * hit.attacker().getState().damageMultiplier());
    }
}
