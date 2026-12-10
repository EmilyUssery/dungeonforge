package dungeonforge.damage;

import java.util.ArrayList;
import java.util.List;

/**
 * The steps, in order. Order is the whole design: read standard() from top to bottom and you
 * have read every rule that decides what a monster's blow costs the player.
 */
public final class DamagePipeline {

    private final List<DamageStep> steps = new ArrayList<>();

    /** The rules the game ships with. Adding a rule is one class and one line here. */
    public static DamagePipeline standard() {
        return new DamagePipeline()
                .then(new StateMultiplierStep())
                .then(new RangedPenaltyStep())
                .then(new DefenseStep())
                .then(new MinimumDamageStep());
    }

    public DamagePipeline then(DamageStep step) {
        if (step == null) throw new IllegalArgumentException("a pipeline step cannot be null");
        steps.add(step);
        return this;
    }

    /** What the hit is finally worth: the attacker's attack power, run through every step. */
    public int resolve(Hit hit) {
        int amount = hit.attacker().getAttackPower();
        for (DamageStep step : steps) amount = step.apply(hit, amount);
        return amount;
    }

    /**
     * The amount before any step and after each one, so trace(hit).length == size() + 1 and
     * the last element equals resolve(hit). This is how you see a rule working.
     */
    public int[] trace(Hit hit) {
        int[] out = new int[steps.size() + 1];
        out[0] = hit.attacker().getAttackPower();
        for (int i = 0; i < steps.size(); i++) out[i + 1] = steps.get(i).apply(hit, out[i]);
        return out;
    }

    public List<String> stepNames() {
        List<String> names = new ArrayList<>();
        for (DamageStep step : steps) names.add(step.name());
        return names;
    }

    public int size() { return steps.size(); }
}
