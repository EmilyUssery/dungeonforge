package dungeonforge.damage;

import dungeonforge.behavior.Action;
import dungeonforge.core.Monster;
import dungeonforge.core.Player;

/**
 * One blow, before anybody has decided what it is worth. This is what travels down the
 * pipeline: every step is handed the same Hit and the running amount, and nothing else.
 *
 * It is a record on purpose. A step can read the attacker, the defender and the kind of blow,
 * and it cannot change any of them, so no step can sabotage the one after it.
 */
public record Hit(Monster attacker, Player defender, Action.Type kind) {

    public boolean isRanged() { return kind == Action.Type.RANGED_ATTACK; }
}
