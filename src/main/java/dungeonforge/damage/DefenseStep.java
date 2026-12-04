package dungeonforge.damage;

/** WEEK 14 -- the defender's total defense comes off the blow. The floor comes later. */
public class DefenseStep implements DamageStep {

    @Override
    public int apply(Hit hit, int amount) {
        return amount - hit.defender().getDefense();
    }
}
