package dungeonforge.damage;

import dungeonforge.behavior.Action;
import dungeonforge.core.Monster;
import dungeonforge.core.Player;

/**
 * WEEK 14 -- PIPELINE. One blow, before anybody has decided what it is worth.
 * Immutable: every step sees the same hit; only the running amount changes between steps.
 */
public record Hit(Monster attacker, Player defender, Action.Type kind) {

    public boolean isRanged() { return kind == Action.Type.RANGED_ATTACK; }
}
