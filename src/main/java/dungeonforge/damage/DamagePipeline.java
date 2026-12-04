package dungeonforge.damage;

import java.util.ArrayList;
import java.util.List;

/**
 * WEEK 14 -- PIPELINE. An ordered list of damage rules. Every step runs, in order, and each one
 * receives the amount the step before it produced. The order is part of the rules.
 */
public class DamagePipeline {

    private final List<DamageStep> steps = new ArrayList<>();

    /** The rules the game actually plays by. */
    public static DamagePipeline standard() {
        return new DamagePipeline()
                .then(new StateMultiplierStep())
                .then(new RangedPenaltyStep())
                .then(new DefenseStep())
                .then(new MinimumDamageStep());
    }

    /** Adds a step to the end and returns this pipeline, so calls can be chained. */
    public DamagePipeline then(DamageStep step) {
        if (step == null) throw new IllegalArgumentException("A pipeline step cannot be null");
        steps.add(step);
        return this;
    }

    /** What the hit is finally worth: the attacker's attack power through every step. */
    public int resolve(Hit hit) {
        int amount = hit.attacker().getAttackPower();
        for (DamageStep step : steps) amount = step.apply(hit, amount);
        return amount;
    }

    /** The amount before any step, then after each one: size() + 1 numbers. */
    public int[] trace(Hit hit) {
        int[] out = new int[steps.size() + 1];
        out[0] = hit.attacker().getAttackPower();
        for (int i = 0; i < steps.size(); i++) {
            out[i + 1] = steps.get(i).apply(hit, out[i]);
        }
        return out;
    }

    public List<String> stepNames() {
        List<String> names = new ArrayList<>();
        for (DamageStep step : steps) names.add(step.name());
        return names;
    }

    public int size() { return steps.size(); }
}
