package dungeonforge;

import dungeonforge.config.GameConfig;
import dungeonforge.config.RandomSource;
import dungeonforge.core.DungeonLevel;
import dungeonforge.core.GameWorld;
import dungeonforge.core.Room;
import dungeonforge.factory.CryptThemeKit;
import dungeonforge.factory.MonsterFactory;
import dungeonforge.generate.CaveGenerator;
import dungeonforge.generate.CorridorGenerator;
import dungeonforge.generate.LevelGenerator;
import dungeonforge.generate.RingGenerator;
import dungeonforge.generate.SpokeGenerator;
import dungeonforge.session.GameSession;
import dungeonforge.core.Player;
import dungeonforge.events.DamageMeter;
import dungeonforge.events.EventBus;
import dungeonforge.events.EventType;
import dungeonforge.events.GameEvent;
import dungeonforge.items.Chest;
import dungeonforge.legacy.LegacyBestiaryAdapter;
import java.util.ArrayList;
import dungeonforge.factory.BossRoomPopulator;
import dungeonforge.items.Key;
import dungeonforge.items.LockedChest;
import dungeonforge.items.Treasure;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Week 15, the tidy-up half of the sprint: US-12.1, US-12.2 and US-12.3. Each story has its own
 * section and says so when it has to change a test an earlier week wrote.
 */
public class TidyUpTest {

    @BeforeEach
    void setUp() {
        GameConfig.resetForTests();
        RandomSource.resetForTests();
    }

    // ---------------------------------------------------------------- helpers

    private static final Map<String, String> OPPOSITE =
            Map.of("north", "south", "south", "north", "east", "west", "west", "east");
    private static final Map<String, int[]> STEP = Map.of(
            "north", new int[] {0, -1}, "south", new int[] {0, 1},
            "east", new int[] {1, 0}, "west", new int[] {-1, 0});

    private static List<LevelGenerator> allShapes() {
        return List.of(new CorridorGenerator(), new CaveGenerator(), new RingGenerator(), new SpokeGenerator());
    }

    private static DungeonLevel level(LevelGenerator shape, int rooms) {
        return shape.generate(1, new CryptThemeKit(new MonsterFactory()), rooms, false);
    }

    /** Every level of the worlds made from seeds 1..count. */
    private static List<DungeonLevel> levelsFromSeeds(int count) {
        List<DungeonLevel> out = new java.util.ArrayList<>();
        for (long seed = 1; seed <= count; seed++) {
            RandomSource.getInstance().reseed(seed);
            GameWorld world = GameSession.buildWorldOnly("Tester");
            out.addAll(world.getLevels());
        }
        return out;
    }

    private static List<GameEvent> record(GameSession s, EventType type) {
        List<GameEvent> seen = new ArrayList<>();
        s.getBus().subscribe(e -> { if (e.getType() == type) seen.add(e); });
        return seen;
    }

    private static String said(GameSession s, int from) {
        return String.join("\n", s.transcript().subList(from, s.transcript().size()));
    }

    /** An empty room with a locked chest worth 400g on the floor and a key for it in the pack. */
    private static GameSession standingAtA(String lockId, String keyOpens) {
        GameSession s = GameSession.start("Tester");
        Room here = s.getContext().getCurrentRoom();
        here.getMonsters().clear();
        here.getFloorItems().clear();
        Chest hoard = new Chest("Test Hoard");
        hoard.add(new Treasure("Test Crown", 1.0, 300));
        hoard.add(new Treasure("Test Gem", 0.2, 100));
        here.addItem(new LockedChest(hoard, lockId));
        s.getPlayer().addItem(new Key("Test Key", keyOpens));
        s.getContext().syncState();
        return s;
    }

    private static GameSession playWalkthrough() throws Exception {
        GameSession s = GameSession.start("Delver");
        for (String line : Files.readAllLines(Path.of("scripts/walkthrough15.txt"))) {
            if (!s.isRunning()) break;
            s.runLine(line);
        }
        return s;
    }

    // ===================== US-12.1 : the map agrees with the compass =====================

    @Test
    void everyDoorLeadsBackTheOppositeWay() {
        for (LevelGenerator shape : allShapes()) {
            for (Room from : level(shape, 8).getRooms()) {
                for (var door : from.getExits().entrySet()) {
                    Room back = door.getValue().getExit(OPPOSITE.get(door.getKey()));
                    assertSame(from, back, shape.shapeName() + ": " + door.getKey() + " out of "
                            + from.getId() + " does not come back " + OPPOSITE.get(door.getKey()));
                }
            }
        }
    }

    @Test
    void everyDoorIsExactlyOneSquareAwayInItsDirection() {
        int doors = 0;
        for (DungeonLevel level : levelsFromSeeds(50)) {
            for (Room from : level.getRooms()) {
                for (var door : from.getExits().entrySet()) {
                    if (door.getKey().equals("down")) continue;   // the stairs lead off this grid
                    int[] step = STEP.get(door.getKey());
                    Room to = door.getValue();
                    assertEquals(from.getX() + step[0], to.getX(), from.getId() + " " + door.getKey());
                    assertEquals(from.getY() + step[1], to.getY(), from.getId() + " " + door.getKey());
                    doors++;
                }
            }
        }
        assertTrue(doors > 1000, "50 worlds is a sample, not one dungeon: " + doors + " doors checked");
    }

    @Test
    void everyRoomIsPlacedAndNoTwoShareASquare() {
        for (DungeonLevel level : levelsFromSeeds(50)) {
            Set<String> squares = new HashSet<>();
            Room entrance = level.getRooms().get(0);
            assertEquals(0, entrance.getX());
            assertEquals(0, entrance.getY());
            for (Room r : level.getRooms()) {
                assertTrue(r.isPlaced(), r.getId());
                assertTrue(squares.add(r.getX() + "," + r.getY()), r.getId() + " is standing on someone");
            }
        }
    }

    @Test
    void theRingIsALoopYouCanWalkAllTheWayRound() {
        DungeonLevel ring = level(new RingGenerator(), 8);
        for (Room r : ring.getRooms()) assertEquals(2, r.getExits().size(), r.getId() + " is on a loop");
        Room start = ring.getRooms().get(0), at = start, came = null;
        for (int step = 0; step < 8; step++) {
            Room next = null;
            for (Room n : at.getExits().values()) if (n != came) { next = n; break; }
            came = at;
            at = next;
        }
        assertSame(start, at, "eight doors forward and you are back where you began");
    }

    @Test
    void anOddRingKeepsItsLoopAndHangsTheSpareRoomOffTheSide() {
        DungeonLevel ring = level(new RingGenerator(), 7);
        assertEquals(7, ring.getRooms().size());
        long deadEnds = ring.getRooms().stream().filter(r -> r.getExits().size() == 1).count();
        assertEquals(1, deadEnds);
    }

    @Test
    void aShapeThatInsistsOnAnImpossibleDoorFailsLoudly() {
        LevelGenerator broken = new LevelGenerator() {
            @Override protected void connectRooms(DungeonLevel level) {
                List<Room> rooms = level.getRooms();
                connect(rooms.get(0), "north", rooms.get(1));
                connect(rooms.get(1), "north", rooms.get(0));   // (0,-1) north is (0,-2), not (0,0)
            }
            @Override public String shapeName() { return "broken"; }
        };
        assertThrows(IllegalStateException.class, () -> level(broken, 4));
    }

    // ===================== US-12.2 : the small debts =====================

    private static int count(String haystack, String needle) {
        int n = 0, at = 0;
        while ((at = haystack.indexOf(needle, at)) >= 0) { n++; at += needle.length(); }
        return n;
    }

    @Test
    void theConsoleShowsAPromptBeforeEveryLineItReads() {
        GameSession s = GameSession.start("Tester");
        java.io.ByteArrayOutputStream bytes = new java.io.ByteArrayOutputStream();
        Main.play(s, new java.io.BufferedReader(new java.io.StringReader("look\nstatus\n")),
                new java.io.PrintStream(bytes, true));
        String shown = bytes.toString();
        assertEquals(3, count(shown, "] > "), "before look, before status, and before end of input");
        assertTrue(shown.contains("HP " + s.getPlayer().getHp() + "/" + s.getPlayer().getMaxHp()));
    }

    @Test
    void theConsoleStopsPromptingWhenTheSessionStops() {
        GameSession s = GameSession.start("Tester");
        java.io.ByteArrayOutputStream bytes = new java.io.ByteArrayOutputStream();
        Main.play(s, new java.io.BufferedReader(new java.io.StringReader("quit\nlook\nlook\n")),
                new java.io.PrintStream(bytes, true));
        assertEquals(1, count(bytes.toString(), "] > "), "nothing is read after quit");
    }

    @Test
    void diceAverageIsRoundedDownOnceNotOncePerDie() {
        assertEquals(3, LegacyBestiaryAdapter.attackFrom("1d6"), "3.5 -> 3");
        assertEquals(7, LegacyBestiaryAdapter.attackFrom("2d6"), "7, not 2 x 3");
        assertEquals(10, LegacyBestiaryAdapter.attackFrom("3d6"), "10.5 -> 10, not 9");
        assertEquals(10, LegacyBestiaryAdapter.attackFrom("2d6+3"));
        assertEquals(6, LegacyBestiaryAdapter.attackFrom("2D4 + 1"), "capitals and spaces");
        assertEquals(7, LegacyBestiaryAdapter.attackFrom("7"), "a flat number is a flat number");
    }

    @Test
    void aMinusBonusIsSubtractedNotMistakenForTheSides() {
        assertEquals(2, LegacyBestiaryAdapter.attackFrom("1d8-2"), "4 - 2; Week 12 made this a d6");
        assertEquals(4, LegacyBestiaryAdapter.attackFrom("2d6-3"));
        assertEquals(1, LegacyBestiaryAdapter.attackFrom("1d4-5"), "never below one");
    }

    @Test
    void theDamageWarningComesBackAfterThePlayerRecovers() {
        Player p = new Player("Tester");
        EventBus bus = new EventBus();
        List<String> heard = new ArrayList<>();
        bus.subscribe(e -> { if (e.getType() == EventType.MESSAGE && String.valueOf(e.get("text")).contains("DANGER")) heard.add("!"); });
        bus.subscribe(new DamageMeter(bus, p, 0.25));
        int low = (int) Math.round(0.25 * p.getMaxHp()) - 2;
        int[] hpAtEachHit = { low, low - 1, p.getMaxHp() - 5, low };
        for (int hp : hpAtEachHit) {
            p.setHp(hp);
            bus.publish(GameEvent.of(EventType.DAMAGE_TAKEN, "amount", 1));
        }
        assertEquals(2, heard.size(), "warn, stay quiet while still low, recover, warn again");
    }

    @Test
    void theDamageWarningDoesNotRepeatWhileThePlayerStaysLow() {
        Player p = new Player("Tester");
        EventBus bus = new EventBus();
        List<String> heard = new ArrayList<>();
        bus.subscribe(e -> { if (e.getType() == EventType.MESSAGE && String.valueOf(e.get("text")).contains("DANGER")) heard.add("!"); });
        bus.subscribe(new DamageMeter(bus, p, 0.25));
        for (int hp = 15; hp > 5; hp--) {
            p.setHp(hp);
            bus.publish(GameEvent.of(EventType.DAMAGE_TAKEN, "amount", 1));
        }
        assertEquals(1, heard.size(), "a warning per dip, not per hit");
    }

    @Test
    void chestNoLongerCarriesItsDeprecatedAlias() {
        for (java.lang.reflect.Method m : Chest.class.getDeclaredMethods()) {
            assertNotEquals("totalValue", m.getName(), "getValue() has done this job since Week 13");
        }
    }

    // ===================== US-12.3 : the delve can be won =====================

    @Test
    void openingTheHoardWinsAndPaysOutWhatIsInIt() {
        GameSession s = standingAtA(BossRoomPopulator.HOARD_LOCK, BossRoomPopulator.HOARD_LOCK);
        List<GameEvent> survived = record(s, EventType.DELVE_SURVIVED);
        int goldBefore = s.getPlayer().getGold();
        s.runLine("unlock");
        assertTrue(s.getContext().isWon());
        assertEquals(1, survived.size(), "the event two listeners have waited for since Week 5");
        assertEquals(goldBefore + 400, s.getPlayer().getGold(), "the hoard's value is paid out");
        assertEquals(s.getPlayer().getGold(), survived.get(0).getInt("gold"));
        assertTrue(s.getContext().getState().isTerminal());
    }

    @Test
    void openingAnyOtherLockDoesNotWin() {
        GameSession s = standingAtA("cellar", "cellar");
        List<GameEvent> survived = record(s, EventType.DELVE_SURVIVED);
        s.runLine("unlock");
        assertFalse(s.getContext().isWon());
        assertEquals(0, survived.size());
        assertFalse(s.getContext().getState().isTerminal());
    }

    @Test
    void winningUnlocksSurvivorAndSaysVictory() {
        GameSession s = standingAtA(BossRoomPopulator.HOARD_LOCK, BossRoomPopulator.HOARD_LOCK);
        int mark = s.transcript().size();
        s.runLine("unlock");
        String after = said(s, mark);
        assertTrue(after.contains("Survivor"), "AchievementSystem has had this case since Week 5");
        assertTrue(after.contains("VICTORY"));
    }

    @Test
    void deadQuitAndWonAreThreeDifferentEndings() {
        GameSession won = standingAtA(BossRoomPopulator.HOARD_LOCK, BossRoomPopulator.HOARD_LOCK);
        int m1 = won.transcript().size();
        won.runLine("unlock");

        GameSession quit = GameSession.start("Tester");
        int m2 = quit.transcript().size();
        quit.runLine("quit");

        GameSession dead = GameSession.start("Tester");
        int m3 = dead.transcript().size();
        dead.getPlayer().takeDamage(10_000);
        dead.getContext().syncState();

        assertTrue(said(won, m1).contains("VICTORY"));
        assertTrue(said(quit, m2).contains("leave the dungeon"));
        assertFalse(said(quit, m2).contains("VICTORY"), "walking away is not winning");
        assertTrue(said(dead, m3).contains("YOU DIED"));
        assertFalse(quit.getContext().isWon());
        assertFalse(dead.getContext().isWon());
    }

    @Test
    void aHoardPickedUpStillLockedCanBeOpenedFromThePack() {
        GameSession s = standingAtA(BossRoomPopulator.HOARD_LOCK, BossRoomPopulator.HOARD_LOCK);
        s.runLine("take test hoard");
        assertTrue(s.getContext().getCurrentRoom().getFloorItems().isEmpty(), "it is in the pack now");
        s.runLine("unlock");
        assertTrue(s.getContext().isWon(), "Week 14's unlock only looked at the floor");
    }

    @Test
    void aDeadPlayerCannotClaimVictory() {
        GameSession s = GameSession.start("Tester");
        s.getPlayer().takeDamage(10_000);
        s.getContext().claimVictory(500);
        assertFalse(s.getContext().isWon());
    }

    @Test
    void afterVictoryTheGameDoesNotGoOnAndCannotBeUndone() {
        GameSession s = standingAtA(BossRoomPopulator.HOARD_LOCK, BossRoomPopulator.HOARD_LOCK);
        s.runLine("unlock");
        int gold = s.getPlayer().getGold();
        Room here = s.getContext().getCurrentRoom();
        s.runLine("undo");
        s.runLine("north");
        assertTrue(s.getContext().isWon());
        assertSame(here, s.getContext().getCurrentRoom());
        assertEquals(gold, s.getPlayer().getGold());
    }

    @Test
    void theWeek15WalkthroughWinsOnTheDefaultSeed() throws Exception {
        GameSession s = playWalkthrough();
        assertTrue(s.getPlayer().isAlive());
        assertTrue(s.getContext().isWon(), "107 keystrokes from the entrance to daylight");
    }
}
