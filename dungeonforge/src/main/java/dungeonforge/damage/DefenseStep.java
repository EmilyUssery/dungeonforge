package dungeonforge.damage;

/**
 * The defender's defense comes off the blow. For eleven weeks Entity carried a defense field,
 * config.json set it to 3, the status line printed it, and no line of code ever subtracted it.
 *
 * Where this step sits in DamagePipeline.standard() is a rule in its own right: after the
 * multipliers, so armor blunts the blow that actually arrives, and before the floor, so a
 * well-armored player still feels every hit.
 */
public final class DefenseStep implements DamageStep {
    @Override
    public int apply(Hit hit, int amount) {
        return amount - hit.defender().getDefense();
    }
}
