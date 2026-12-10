package dungeonforge;

import dungeonforge.config.GameConfig;
import dungeonforge.config.RandomSource;
import dungeonforge.core.Player;
import dungeonforge.events.DamageMeter;
import dungeonforge.events.EventBus;
import dungeonforge.events.EventType;
import dungeonforge.events.GameEvent;
import dungeonforge.items.BasicWeapon;
import dungeonforge.items.EnchantmentRegistry;
import dungeonforge.items.Weapon;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

public class CarryOverTest {

    @BeforeEach
    void setUp() {
        GameConfig.resetForTests();
        RandomSource.resetForTests();
    }

    // ===================== US-8.5 : the carry-over =====================

    @Test
    void enchantmentNamesAreCaseAndWhitespaceInsensitive() {
        assertTrue(EnchantmentRegistry.isKnown("FLAMING"), "a player typing in caps is not an error");
        assertTrue(EnchantmentRegistry.isKnown("  frost  "));
        assertTrue(EnchantmentRegistry.isKnown("Vampiric"), "nor is ordinary capitalisation");

        Weapon w = EnchantmentRegistry.apply("  FLAMING ", new BasicWeapon("Iron Sword", 3.0, 40, 8));
        assertEquals("Flaming Iron Sword", w.getName());

        assertFalse(EnchantmentRegistry.isKnown("sparkly"), "unknown is still unknown");
    }

    @Test
    void theMonsterStateEventIsSpelledCorrectly() {
        assertNotNull(EventType.valueOf("MONSTER_STATE_CHANGED"));
        for (EventType t : EventType.values()) {
            assertFalse(t.name().contains("SATE"), "left-over typo: " + t.name());
        }
    }

    // ==================== US-9.4, carried from spring 9 =========================

    @Test
    void theDamageWarningTracksThePlayersOwnMaximumNotTheStartingValue() {
        Player p = new Player("Tester");
        EventBus bus = new EventBus();
        List<String> heard = new ArrayList<>();
        bus.subscribe(e -> { if (e.getType() == EventType.MESSAGE) heard.add(String.valueOf(e.get("text")));});
        bus.subscribe(new DamageMeter(bus, p, 0.25));

        int originalMax = p.getMaxHp(); // 80
        p.setMaxHp(originalMax * 2); // 160

        int between  = (int)Math.round(0.25 * originalMax) + 10;

        p.setHp((int)Math.round(0.25 * p.getMaxHp()) + 10);
        bus.publish(GameEvent.of(EventType.DAMAGE_TAKEN, "amount", 1));
        assertTrue(heard.stream().noneMatch( s -> s.contains("DANGER")), "50 of 160 is not nearly dead");

        p.setHp(between);
        bus.publish(GameEvent.of(EventType.DAMAGE_TAKEN, "amount", 1));
        assertTrue(heard.stream().anyMatch( s -> s.contains("DANGER")),
                "30 of 160 is below a quarter, so the warning must fire");
    }

    // ===================== US-10.4 : the Sprint 10 carry-over =====================

    /** Collects every event of one type, so a test can count them instead of reading prose. */
    private static List<GameEvent> record(dungeonforge.session.GameSession s, EventType type) {
        List<GameEvent> seen = new ArrayList<>();
        s.getBus().subscribe(e -> { if (e.getType() == type) seen.add(e); });
        return seen;
    }

    /** Puts the player in the last room of a level with nothing alive in it, facing the stairs. */
    private static void standAtStairs(dungeonforge.session.GameSession s, int levelIndex) {
        List<dungeonforge.core.Room> rooms = s.getWorld().getLevels().get(levelIndex).getRooms();
        dungeonforge.core.Room last = rooms.get(rooms.size() - 1);
        last.getMonsters().clear();
        s.getContext().setCurrentRoom(last);
        s.getContext().syncState();
    }

    @Test
    void goingDownAStaircasePublishesLevelEnteredWithTheNewDepthAndTheme() {
        for (long seed : new long[] {1L, 7L, 20260818L}) {
            RandomSource.getInstance().reseed(seed);
            dungeonforge.session.GameSession s = dungeonforge.session.GameSession.start("Tester");
            List<GameEvent> seen = record(s, EventType.LEVEL_ENTERED);
            standAtStairs(s, 0);
            s.runLine("down");
            assertEquals(1, seen.size(), "seed " + seed + ": one staircase, one event");
            assertEquals(2, seen.get(0).getInt("depth"));
            assertEquals(s.getWorld().getLevels().get(1).getThemeName(), seen.get(0).getString("theme"));
        }
    }

    @Test
    void movingWithinALevelPublishesNoLevelEntered() {
        dungeonforge.session.GameSession s = dungeonforge.session.GameSession.start("Tester");
        List<GameEvent> seen = record(s, EventType.LEVEL_ENTERED);
        String way = s.getContext().getCurrentRoom().getExits().keySet().iterator().next();
        s.runLine(way);
        assertEquals(0, seen.size(), "a doorway is not a staircase");
    }

    @Test
    void reachingLevelThreeUnlocksTheAchievementThatWasUnreachable() {
        dungeonforge.session.GameSession s = dungeonforge.session.GameSession.start("Tester");
        standAtStairs(s, 0);
        s.runLine("down");
        s.runLine("quests");
        assertFalse(String.join("\n", s.transcript()).contains("Deep Delver"), "level 2 is not deep");
        standAtStairs(s, 1);
        s.runLine("down");
        assertTrue(String.join("\n", s.transcript()).contains("Deep Delver"),
                "the achievement name is in AchievementSystem and has been since Week 5");
    }

    @Test
    void anItemTooHeavyToTakeStaysWhereItWas() {
        dungeonforge.session.GameSession s = dungeonforge.session.GameSession.start("Tester");
        dungeonforge.core.Room here = s.getContext().getCurrentRoom();
        dungeonforge.items.Armor anvil = new dungeonforge.items.Armor("Test Anvil", 99.0, 5, 1);
        dungeonforge.items.Chest crate = new dungeonforge.items.Chest("Test Crate");
        dungeonforge.items.Armor ingot = new dungeonforge.items.Armor("Test Ingot", 99.0, 5, 1);
        crate.add(ingot);
        here.addItem(anvil);
        here.addItem(crate);
        s.runLine("take test anvil");
        assertNull(s.getPlayer().findItem("test anvil"), "99kg does not fit in a 60kg pack");
        assertTrue(here.getFloorItems().contains(anvil), "and a refusal must not destroy the item");
        s.runLine("take test ingot");
        assertNull(s.getPlayer().findItem("test ingot"));
        assertTrue(crate.getContents().contains(ingot), "the same holds for something inside a chest");
    }

    @Test
    void gameWorldNoLongerCarriesTheDeadCopyOfPopulatorFor() throws Exception {
        for (java.lang.reflect.Method m : dungeonforge.core.GameWorld.class.getDeclaredMethods()) {
            assertNotEquals("populatorFor", m.getName(),
                    "LevelGenerator owns that choice since Week 10; this copy had no caller");
        }
    }
}
