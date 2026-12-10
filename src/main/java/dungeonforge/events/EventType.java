package dungeonforge.events;

/** WEEK 5 -- OBSERVER. The vocabulary the model publishes. */
public enum EventType {
    DAMAGE_DEALT,
    DAMAGE_TAKEN,
    MONSTER_DIED,
    MONSTER_FLED,
    MONSTER_HEALED,
    PLAYER_HEALED,
    MONSTER_STATE_CHANGED,
    STRATEGY_CHANGED,
    XP_GAINED,
    GOLD_GAINED,
    LEVEL_ENTERED,
    ROOM_CLEARED,
    PLAYER_DIED,
    DELVE_SURVIVED,
    MESSAGE,
    /** WEEK 15 (US-12.4): the end of one runLine. Prints nothing; the GUI refreshes on it. */
    TURN_ENDED
}
