package dungeonforge;

import dungeonforge.config.GameConfig;
import dungeonforge.config.RandomSource;
import dungeonforge.core.DungeonLevel;
import dungeonforge.core.Monster;
import dungeonforge.core.Room;
import dungeonforge.events.CombatLog;
import dungeonforge.events.EventType;
import dungeonforge.events.GameEvent;
import dungeonforge.gui.GameViewModel;
import dungeonforge.gui.MapPainter;
import dungeonforge.gui.MapSnapshot;
import dungeonforge.gui.PackNode;
import dungeonforge.gui.AsciiRenderer;
import dungeonforge.gui.FogOfWarRenderer;
import dungeonforge.gui.GameController;
import dungeonforge.gui.PlayController;
import dungeonforge.gui.ReplayController;
import dungeonforge.gui.TileRenderer;
import dungeonforge.gui.TilesRenderer;
import javafx.scene.input.KeyCode;
import dungeonforge.items.Chest;
import dungeonforge.items.LockedChest;
import dungeonforge.items.Treasure;
import dungeonforge.session.GameSession;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Week 15: MVC. US-12.4 tests the model's observable face; US-12.5 the window's wiring; US-12.6
 * the controller and the tile renderer as swappable strategies. Nothing here opens a window:
 * JavaFX properties and observable lists work without the toolkit, and FXML is checked as the
 * XML file it is.
 */
public class MvcTest {

    private GameViewModel vm;
    private GameSession session;

    @BeforeEach
    void setUp() {
        GameConfig.resetForTests();
        RandomSource.resetForTests();
        vm = new GameViewModel();
        session = GameSession.start("Tester", vm);
        vm.watch(session);
    }

    // ---------------------------------------------------------------- helpers

    static String codeOnly(String src) {
        return src.replaceAll("(?s)/\\*.*?\\*/", "").replaceAll("(?m)//.*$", "");
    }

    static String source(String relPath) throws Exception {
        return codeOnly(Files.readString(Path.of("src/main/java/dungeonforge/" + relPath)));
    }

    static int countOf(String haystack, String needle) {
        int n = 0, at = 0;
        while ((at = haystack.indexOf(needle, at)) >= 0) { n++; at += needle.length(); }
        return n;
    }

    static List<String> walkthrough() throws Exception {
        List<String> out = new ArrayList<>();
        for (String l : Files.readAllLines(Path.of("scripts/walkthrough15.txt"))) if (!l.isBlank()) out.add(l);
        return out;
    }

    /** Clears the room and puts one hunting monster in it, so the next turn is a fight. */
    private Monster startAFight() {
        Room here = session.getContext().getCurrentRoom();
        here.getMonsters().clear();
        Monster m = new Monster("Test Ghoul", 500, 6, 5);
        m.setStrategy(new dungeonforge.behavior.AggressiveStrategy());
        m.restoreState(new dungeonforge.states.HuntingState());
        here.addMonster(m);
        session.runLine("look");
        return m;
    }

    private MapSnapshot map() { return vm.mapProperty().get(); }

    private Set<String> doorsOnTheMap() {
        Set<String> doors = new TreeSet<>();
        for (MapSnapshot.Tile t : map().tiles()) if (t.door() != null) doors.add(t.door());
        return doors;
    }

    // ===================== US-12.4 : a model the view can watch =====================

    @Test
    void everyTurnEndsWithExactlyOneTurnEndedEvent() {
        List<GameEvent> ends = new ArrayList<>();
        session.getBus().subscribe(e -> { if (e.getType() == EventType.TURN_ENDED) ends.add(e); });
        for (String line : List.of("look", "status", "nonsense", "", "inventory")) session.runLine(line);
        assertEquals(5, ends.size(), "one per runLine, refused and blank lines included");
        assertEquals("nonsense", ends.get(2).getString("line"));
    }

    @Test
    void turnEndedPrintsNothingAnywhere() {
        CombatLog formatter = new CombatLog(5);
        formatter.onEvent(GameEvent.of(EventType.TURN_ENDED, "line", "look"));
        assertTrue(formatter.getLines().isEmpty(), "the console and the transcript must not change");
    }

    @Test
    void anEventThatPrintsNothingAddsNothingToTheTranscript() {
        for (EventType quiet : List.of(EventType.TURN_ENDED, EventType.XP_GAINED, EventType.GOLD_GAINED)) {
            int before = session.transcript().size();
            session.getBus().publish(GameEvent.of(quiet, "amount", 1, "line", "x"));
            assertEquals(before, session.transcript().size(),
                    quiet + ": Week 12's recorder repeated the previous line here");
        }
    }

    @Test
    void theViewModelRefreshesOncePerTurnNotOncePerEvent() {
        int before = vm.refreshCount();
        startAFight();
        session.runLine("attack");
        session.runLine("attack");
        assertEquals(before + 3, vm.refreshCount(), "a fight publishes many events and still one refresh per turn");
    }

    @Test
    void theLogSaysExactlyWhatTheTranscriptSays() throws Exception {
        for (String line : walkthrough().subList(0, 40)) session.runLine(line);
        assertEquals(session.transcript(), vm.getLog(),
                "two views of one model, formatted by the same CombatLog: same lines, same order");
    }

    @Test
    void hitPointsFollowTheModelEvenWhenNoEventSaysSo() {
        startAFight();
        session.runLine("attack");
        int hurt = session.getPlayer().getHp();
        assertEquals(hurt, vm.hpProperty().get());
        session.runLine("undo");
        assertNotEquals(hurt, session.getPlayer().getHp(), "undo restores hit points and publishes no event about it");
        assertEquals(session.getPlayer().getHp(), vm.hpProperty().get(), "the view model pulled the truth anyway");
    }

    @Test
    void theHealthBarIsAFractionAndMovesWithHp() {
        assertEquals(1.0, vm.hpFractionBinding().get(), 1e-9);
        session.getPlayer().takeDamage(20);
        session.runLine("status");
        assertEquals(60.0 / 80.0, vm.hpFractionBinding().get(), 1e-9);
    }

    @Test
    void aBoundListenerIsToldWhenHpChangesAndNotWhenItDoesNot() {
        List<Number> heard = new ArrayList<>();
        vm.hpProperty().addListener((obs, was, now) -> heard.add(now));
        session.runLine("status");
        assertTrue(heard.isEmpty(), "a turn that changes nothing notifies nobody");
        session.getPlayer().takeDamage(5);
        session.runLine("status");
        assertEquals(List.of(75), heard);
    }

    @Test
    void theMapPutsEveryRoomOfThisLevelOnItsOwnSquare() {
        DungeonLevel level = session.getWorld().getLevels().get(0);
        assertEquals(level.getRooms().size(), map().tiles().size());
        Set<String> squares = new TreeSet<>();
        for (MapSnapshot.Tile t : map().tiles()) {
            assertTrue(t.x() >= 0 && t.x() < map().width() && t.y() >= 0 && t.y() < map().height(), t.roomId());
            assertTrue(squares.add(t.x() + "," + t.y()), t.roomId());
        }
        assertEquals(session.getContext().getCurrentRoom().getId(), map().here().roomId());
    }

    @Test
    void theMapOffersADoorToEachNeighbourButOnlyWhenTheStateLetsYouMove() {
        Room here = session.getContext().getCurrentRoom();
        Set<String> exits = new TreeSet<>(here.getExits().keySet());
        exits.remove("down");
        assertEquals(exits, doorsOnTheMap(), "one clickable tile per door out of this room");
        startAFight();
        assertTrue(doorsOnTheMap().isEmpty(), "Combat allows no direction, so no tile is a door");
    }

    @Test
    void aDoorTileIsOneSquareAwayInTheDirectionItNames() {
        MapSnapshot.Tile me = map().here();
        for (MapSnapshot.Tile t : map().tiles()) {
            if (t.door() == null) continue;
            int dx = t.x() - me.x(), dy = t.y() - me.y();
            switch (t.door()) {
                case "north" -> assertEquals(List.of(0, -1), List.of(dx, dy));
                case "south" -> assertEquals(List.of(0, 1), List.of(dx, dy));
                case "east"  -> assertEquals(List.of(1, 0), List.of(dx, dy));
                case "west"  -> assertEquals(List.of(-1, 0), List.of(dx, dy));
                default -> fail(t.door());
            }
        }
    }

    @Test
    void theMapRemembersWhereYouHaveBeenEvenAfterUndo() {
        long seen = map().tiles().stream().filter(MapSnapshot.Tile::seen).count();
        assertEquals(1, seen, "only the entrance, to begin with");
        String way = doorsOnTheMap().iterator().next();
        session.runLine(way);
        session.runLine("undo");
        assertEquals(2, map().tiles().stream().filter(MapSnapshot.Tile::seen).count(),
                "undo puts you back; it does not make you forget the room");
    }

    @Test
    void theMapIsReplacedOnlyWhenSomethingOnItChanged() {
        int[] redraws = {0};
        vm.mapProperty().addListener((obs, was, now) -> redraws[0]++);
        session.runLine("status");
        session.runLine("quests");
        assertEquals(0, redraws[0], "nothing on the map moved");
        session.runLine(doorsOnTheMap().iterator().next());
        assertEquals(1, redraws[0]);
    }

    @Test
    void theMapShowsAFightOnTheSquareYouAreFightingIn() {
        Monster m = startAFight();
        MapSnapshot.Tile me = map().here();
        assertEquals(MapSnapshot.Kind.MONSTER, me.kind());
        assertEquals(1.0, me.monsterHealth(), 1e-9);
        session.runLine("attack");
        assertEquals(m.hpFraction(), map().here().monsterHealth(), 1e-9, "the health bar follows the monster");
    }

    @Test
    void stairsAndLootAreMarked() {
        DungeonLevel first = session.getWorld().getLevels().get(0);
        Room last = first.getRooms().get(first.getRooms().size() - 1);
        last.getMonsters().clear();
        Room entrance = first.getRooms().get(0);
        entrance.addItem(new Treasure("Test Gem", 0.1, 5));
        session.runLine("status");
        for (MapSnapshot.Tile t : map().tiles()) {
            if (t.roomId().equals(last.getId())) assertEquals(MapSnapshot.Kind.STAIRS, t.kind());
            if (t.roomId().equals(entrance.getId())) assertEquals(MapSnapshot.Kind.LOOT, t.kind());
        }
    }

    @Test
    void thePackIsATreeAndAChestInItOpensLikeAFolder() {
        Chest box = new Chest("Test Box");
        box.add(new Treasure("Test Gem", 0.1, 5));
        box.add(new Treasure("Test Coin", 0.1, 1));
        session.getPlayer().addItem(box);
        Chest shut = new Chest("Test Strongbox");
        shut.add(new Treasure("Test Crown", 1.0, 300));
        session.getPlayer().addItem(new LockedChest(shut, "nobody"));
        session.runLine("status");
        PackNode boxNode = null, shutNode = null;
        for (PackNode n : vm.packProperty().get().children()) {
            if (n.label().startsWith("Test Box")) boxNode = n;
            if (n.label().startsWith("Test Strongbox")) shutNode = n;
        }
        assertNotNull(boxNode);
        assertEquals(2, boxNode.children().size(), "Item.children(), copied into the tree");
        assertNotNull(shutNode);
        assertTrue(shutNode.isLeaf(), "a locked chest has no children to show, and PackNode never asked why");
    }

    @Test
    void thePackMarksWhatIsWieldedAndWorn() {
        session.runLine("equip notched shortsword");
        String labels = vm.packProperty().get().children().toString();
        assertTrue(labels.contains("Notched Shortsword") && labels.contains("(wielded)"), labels);
    }

    @Test
    void actionsAreTheStatesVerbsWithoutTheDirections() {
        assertTrue(vm.getActions().contains("take"));
        assertFalse(vm.getActions().contains("attack"));
        startAFight();
        assertEquals("Combat", vm.modeProperty().get());
        assertTrue(vm.getActions().contains("attack"));
        assertFalse(vm.getActions().contains("take"), "the State pattern decides what buttons exist");
        for (String v : vm.getActions()) assertFalse(List.of("north", "south", "east", "west", "down").contains(v), v);
    }

    @Test
    void theOutcomeNamesTheEnding() throws Exception {
        assertEquals("", vm.outcomeProperty().get());
        for (String line : walkthrough()) {
            if (vm.overProperty().get()) break;
            session.runLine(line);
        }
        assertEquals("won", vm.outcomeProperty().get());

        GameViewModel other = new GameViewModel();
        GameSession quitter = GameSession.start("Tester", other);
        other.watch(quitter);
        quitter.runLine("quit");
        assertEquals("left", other.outcomeProperty().get());
        assertFalse(other.runningProperty().get(), "the window closes on this");
    }

    @Test
    void theReadOnlyListsAreTheSameObjectEveryTimeSoListenersSurvive() {
        assertSame(vm.getLog(), vm.getLog());
        assertSame(vm.getActions(), vm.getActions());
        int[] heard = {0};
        vm.getActions().addListener((javafx.collections.ListChangeListener<String>) c -> heard[0]++);
        for (int i = 0; i < 5; i++) System.gc();
        startAFight();
        assertTrue(heard[0] > 0, "a listener on a throw-away wrapper is collected and never hears this");
    }

    @Test
    void theViewCannotWriteBackThroughTheViewModel() {
        assertThrows(UnsupportedOperationException.class, () -> vm.getLog().add("forged"));
        assertThrows(UnsupportedOperationException.class, () -> vm.getActions().clear());
        assertThrows(UnsupportedOperationException.class, () -> map().tiles().clear());
    }

    @Test
    void theViewModelObservesTheGameAndNeverChangesIt() throws Exception {
        for (String file : List.of("gui/GameViewModel.java", "gui/MapSnapshot.java", "gui/PackNode.java")) {
            String src = source(file);
            assertEquals(0, countOf(src, "runLine"), file + ": running commands is the controller's job");
            assertEquals(0, countOf(src, "takeDamage"), file);
            assertEquals(0, countOf(src, ".execute("), file);
            assertEquals(0, countOf(src, "javafx.scene"), file + ": no widgets in the model's face");
        }
        assertEquals(1, countOf(source("gui/GameViewModel.java"), "implements GameEventListener"));
    }

    // ===================== US-12.5 : the window is a composite =====================

    private static final String FXML = "src/main/resources/dungeonforge/gui/dungeon.fxml";
    private static final String FX_NS = "http://javafx.com/fxml/1";

    private static org.w3c.dom.Document fxml() throws Exception {
        var factory = javax.xml.parsers.DocumentBuilderFactory.newInstance();
        factory.setNamespaceAware(true);
        return factory.newDocumentBuilder().parse(Path.of(FXML).toFile());
    }

    private static List<org.w3c.dom.Element> elements(org.w3c.dom.Document doc) {
        List<org.w3c.dom.Element> out = new ArrayList<>();
        var all = doc.getElementsByTagName("*");
        for (int i = 0; i < all.getLength(); i++) out.add((org.w3c.dom.Element) all.item(i));
        return out;
    }

    /** "Label" -> javafx.scene.control.Label, found without starting the toolkit. */
    private static Class<?> nodeClass(String simpleName) {
        for (String pkg : List.of("javafx.scene.control.", "javafx.scene.layout.", "javafx.scene.canvas.")) {
            try { return Class.forName(pkg + simpleName, false, MvcTest.class.getClassLoader()); }
            catch (ClassNotFoundException ignored) { }
        }
        return null;
    }

    private static Class<?> view() throws Exception { return Class.forName("dungeonforge.gui.DungeonView"); }

    @Test
    void everyFxIdInTheLayoutHasAnFxmlFieldOfAFittingType() throws Exception {
        int checked = 0;
        for (var el : elements(fxml())) {
            String id = el.getAttributeNS(FX_NS, "id");
            if (id.isEmpty()) continue;
            var field = view().getDeclaredField(id);
            assertTrue(field.isAnnotationPresent(javafx.fxml.FXML.class), id + " needs @FXML");
            Class<?> type = nodeClass(el.getLocalName());
            assertNotNull(type, el.getLocalName());
            assertTrue(field.getType().isAssignableFrom(type), id + ": " + field.getType().getSimpleName()
                    + " cannot hold a " + type.getSimpleName());
            checked++;
        }
        assertTrue(checked >= 15, "the layout names its parts: " + checked);
    }

    @Test
    void everyFxmlFieldIsNamedInTheLayout() throws Exception {
        Set<String> ids = new TreeSet<>();
        for (var el : elements(fxml())) {
            String id = el.getAttributeNS(FX_NS, "id");
            if (!id.isEmpty()) ids.add(id);
        }
        for (var f : view().getDeclaredFields()) {
            if (f.isAnnotationPresent(javafx.fxml.FXML.class)) assertTrue(ids.contains(f.getName()),
                    f.getName() + " is @FXML but nothing in dungeon.fxml fills it, so it stays null");
        }
    }

    @Test
    void everyHandlerInTheLayoutIsAnFxmlMethod() throws Exception {
        int handlers = 0;
        for (var el : elements(fxml())) {
            String on = el.getAttribute("onAction");
            if (on.isEmpty()) continue;
            var m = view().getDeclaredMethod(on.substring(1));
            assertTrue(m.isAnnotationPresent(javafx.fxml.FXML.class), on);
            handlers++;
        }
        assertTrue(handlers >= 2);
    }

    @Test
    void noFxIdUsesTheTwoNamesFxmlLoaderReserves() throws Exception {
        for (var el : elements(fxml())) {
            String id = el.getAttributeNS(FX_NS, "id");
            assertFalse(List.of("location", "resources").contains(id),
                    id + ": FXMLLoader injects its own URL / ResourceBundle into a field with this name");
        }
    }

    @Test
    void theWindowIsOneTreeWithEveryRegionFilled() throws Exception {
        var doc = fxml();
        var top = doc.getDocumentElement();
        assertEquals("BorderPane", top.getLocalName());
        assertEquals("dungeonforge.gui.DungeonView", top.getAttributeNS(FX_NS, "controller"));
        for (String region : List.of("top", "center", "right", "bottom")) {
            assertEquals(1, top.getElementsByTagName(region).getLength(), region);
        }
        int deepest = 0;
        for (var el : elements(doc)) {
            int depth = 0;
            for (org.w3c.dom.Node n = el; n.getParentNode() != null; n = n.getParentNode()) depth++;
            deepest = Math.max(deepest, depth);
        }
        assertTrue(deepest >= 5, "boxes inside regions inside the window: " + deepest);
    }

    @Test
    void theViewKnowsTheViewModelAndTheControllerAndNothingElse() throws Exception {
        for (String file : List.of("gui/DungeonView.java", "gui/MapPainter.java")) {
            String src = source(file);
            for (String forbidden : List.of("GameSession", "runLine", "getPlayer", "getContext", "dungeonforge.core")) {
                assertEquals(0, countOf(src, forbidden), file + " reached into the model: " + forbidden);
            }
        }
    }

    @Test
    void theControllerRunsWhatIsTypedAndIgnoresBlankLines() {
        PlayController c = new PlayController(session);
        int before = session.transcript().size();
        c.submit("   ");
        c.submit(null);
        assertEquals(before, session.transcript().size());
        c.submit("  STATUS  ");
        assertTrue(session.transcript().size() > before, "the console's parser lower-cases and trims; so does the window");
    }

    @Test
    void theControllerStopsWhenTheGameStops() {
        PlayController c = new PlayController(session);
        c.submit("quit");
        int after = session.transcript().size();
        c.submit("look");
        assertEquals(after, session.transcript().size());
    }

    @Test
    void anArrowKeyWalksExactlyWhereTheWordWould() {
        Room entrance = session.getContext().getCurrentRoom();
        Room north = entrance.getExit("north");
        assertNotNull(north, "the default dungeon opens with a corridor north");
        assertTrue(new PlayController(session).keyPressed(KeyCode.UP));
        assertSame(north, session.getContext().getCurrentRoom());
        session.runLine("undo");
        assertTrue(new PlayController(session).keyPressed(KeyCode.W));
        assertSame(north, session.getContext().getCurrentRoom(), "WASD and the arrows are the same words");
    }

    @Test
    void aKeyThatMeansNothingDoesNothing() {
        int before = vm.refreshCount();
        assertFalse(new PlayController(session).keyPressed(KeyCode.F7));
        assertEquals(before, vm.refreshCount(), "no command, so no turn");
    }

    @Test
    void everyKeyIsAWordTheConsoleAlreadyKnows() throws Exception {
        java.lang.reflect.Field keys = PlayController.class.getDeclaredField("KEYS");
        keys.setAccessible(true);
        @SuppressWarnings("unchecked")
        java.util.Map<KeyCode, String> bindings = (java.util.Map<KeyCode, String>) keys.get(null);
        for (String word : new TreeSet<>(bindings.values())) {
            GameSession fresh = GameSession.start("Tester");
            int mark = fresh.transcript().size();
            fresh.runLine(word);
            String said = String.join("\n", fresh.transcript().subList(mark, fresh.transcript().size()));
            assertFalse(said.contains("You cannot '" + word + "'"), word + " is not a console verb");
        }
    }

    @Test
    void theGuiAddedNoCommandOfItsOwn() throws Exception {
        try (var files = Files.list(Path.of("src/main/java/dungeonforge/gui"))) {
            for (Path p : (Iterable<Path>) files::iterator) {
                String src = codeOnly(Files.readString(p));
                assertEquals(0, countOf(src, "extends AbstractCommand"), p.getFileName().toString());
                assertEquals(0, countOf(src, "implements Command"), p.getFileName().toString());
            }
        }
    }

    @Test
    void aClickOnASquareFindsThatSquareAtAnyWindowSize() {
        MapSnapshot m = map();
        for (double[] size : new double[][] {{800, 600}, {420, 900}, {1600, 500}}) {
            MapPainter.Frame f = MapPainter.frameFor(m, size[0], size[1]);
            for (MapSnapshot.Tile t : m.tiles()) {
                double cx = f.left() + (t.x() + 0.5) * f.size(), cy = f.top() + (t.y() + 0.5) * f.size();
                assertEquals(t, MapPainter.tileAt(m, size[0], size[1], cx, cy), t.roomId() + " at " + size[0] + "x" + size[1]);
            }
            assertNull(MapPainter.tileAt(m, size[0], size[1], 1, 1), "the corner is solid rock");
        }
    }

    @Test
    void clickingTheDoorSquareWalksThroughThatDoor() {
        MapSnapshot m = map();
        MapSnapshot.Tile door = null;
        for (MapSnapshot.Tile t : m.tiles()) if (t.door() != null) door = t;
        assertNotNull(door);
        MapPainter.Frame f = MapPainter.frameFor(m, 800, 600);
        MapSnapshot.Tile clicked = MapPainter.tileAt(m, 800, 600,
                f.left() + (door.x() + 0.5) * f.size(), f.top() + (door.y() + 0.5) * f.size());
        new PlayController(session).submit(clicked.door());
        assertEquals(door.roomId(), session.getContext().getCurrentRoom().getId());
    }

    @Test
    void theAppBuildsOneModelAndHandsItToBothHalves() throws Exception {
        String app = source("gui/DungeonForgeApp.java");
        assertEquals(1, countOf(app, "GameSession.start("));
        assertEquals(1, countOf(app, "new GameViewModel()"));
        assertEquals(1, countOf(app, "setControllerFactory("), "JavaFX asks a factory for the view; we hand it ours");
    }

    // ===================== US-12.6 : the controller and the look are strategies =====================

    @Test
    void bothControllersAreTheSameKindOfThing() {
        assertTrue(GameController.class.isAssignableFrom(PlayController.class));
        assertTrue(GameController.class.isAssignableFrom(ReplayController.class));
        assertTrue(GameController.class.isInterface());
    }

    @Test
    void theViewHoldsControllersOnlyThroughTheInterface() throws Exception {
        String src = source("gui/DungeonView.java");
        assertEquals(0, countOf(src, "PlayController"), "the view must not know which controller it has");
        assertEquals(0, countOf(src, "ReplayController"));
        var ctor = Class.forName("dungeonforge.gui.DungeonView").getConstructors()[0];
        assertEquals(List.of(GameViewModel.class, List.class), List.of(ctor.getParameterTypes()));
    }

    @Test
    void aReplayPlaysTheScriptInOrderWhateverThePlayerTypes() {
        ReplayController replay = new ReplayController(session, List.of("look", "north", "status"));
        replay.submit("attack");
        assertEquals(1, replay.played(), "typed text is ignored; the next scripted line runs");
        Room before = session.getContext().getCurrentRoom();
        replay.submit("quit");
        assertSame(before.getExit("north"), session.getContext().getCurrentRoom(), "the second line was north");
        assertTrue(session.isRunning(), "typing quit during a replay quits nothing");
    }

    @Test
    void underReplayTheArrowsMeanNextAndNotNorth() {
        ReplayController replay = new ReplayController(session, List.of("look", "status"));
        Room here = session.getContext().getCurrentRoom();
        assertFalse(replay.keyPressed(KeyCode.UP), "UP is not one of the replay's keys");
        assertSame(here, session.getContext().getCurrentRoom());
        assertTrue(replay.keyPressed(KeyCode.SPACE));
        assertTrue(replay.keyPressed(KeyCode.RIGHT));
        assertEquals(2, replay.played());
        assertFalse(replay.step(), "the script is over");
        int refreshes = vm.refreshCount();
        replay.keyPressed(KeyCode.SPACE);
        assertEquals(refreshes, vm.refreshCount(), "nothing left to play, so nothing runs");
    }

    @Test
    void replayingTheWalkthroughWinsAndTheWindowSaysWhatTheConsoleSays() throws Exception {
        ReplayController replay = new ReplayController(session, ReplayController.readScript(Path.of("scripts/walkthrough15.txt")));
        while (replay.step()) { }
        assertEquals("won", vm.outcomeProperty().get());
        assertEquals(session.transcript(), vm.getLog());
    }

    @Test
    void aPlayerCanTakeOverAReplayHalfwayBecauseBothDriveOneSession() throws Exception {
        List<String> script = ReplayController.readScript(Path.of("scripts/walkthrough15.txt"));
        ReplayController replay = new ReplayController(session, script);
        GameController play = new PlayController(session);
        for (int i = 0; i < 20; i++) replay.step();
        int hp = session.getPlayer().getHp();
        String room = session.getContext().getCurrentRoom().getId();
        play.submit("status");
        assertEquals(room, session.getContext().getCurrentRoom().getId(), "same game, same room, new hands");
        assertEquals(hp, session.getPlayer().getHp());
        assertEquals(21, vm.refreshCount() - 1, "twenty replayed turns and one played one, one view model");
    }

    @Test
    void theAppOffersReplayFirstOnlyWhenAskedTo() throws Exception {
        var choose = Class.forName("dungeonforge.gui.DungeonForgeApp")
                .getDeclaredMethod("controllersFor", java.util.Map.class, GameSession.class);
        choose.setAccessible(true);
        @SuppressWarnings("unchecked")
        List<GameController> plain = (List<GameController>) choose.invoke(null, java.util.Map.of(), session);
        assertEquals(List.of("play"), plain.stream().map(GameController::name).toList());
        @SuppressWarnings("unchecked")
        List<GameController> replay = (List<GameController>) choose.invoke(null,
                java.util.Map.of("replay", "scripts/walkthrough15.txt"), session);
        assertEquals(List.of("replay", "play"), replay.stream().map(GameController::name).toList());
    }

    @Test
    void theThreeLooksAreOneInterface() {
        for (TileRenderer r : List.of(new TilesRenderer(), new AsciiRenderer(), new FogOfWarRenderer(new AsciiRenderer()))) {
            assertNotNull(r.name());
        }
        assertEquals("fog(ascii)", new FogOfWarRenderer(new AsciiRenderer()).name(), "the fog wraps another look");
    }

    @Test
    void fogShowsWhereYouHaveBeenAndTheDoorsOutAndNothingElse() {
        TileRenderer fog = new FogOfWarRenderer(new TilesRenderer());
        TileRenderer clear = new TilesRenderer();
        int hidden = 0;
        for (MapSnapshot.Tile t : map().tiles()) {
            assertTrue(clear.reveals(t));
            boolean shouldShow = t.here() || t.seen() || t.door() != null;
            assertEquals(shouldShow, fog.reveals(t), t.roomId());
            if (!shouldShow) hidden++;
        }
        assertTrue(hidden > 0, "at the entrance, most of the level is still dark");
    }

    @Test
    void thePainterDecidesWhereAndTheRendererDecidesHow() throws Exception {
        String painter = source("gui/MapPainter.java");
        assertEquals(0, countOf(painter, "fillText"), "no glyph is drawn by the painter any more");
        assertEquals(1, countOf(painter, "renderer.drawTile("));
        assertEquals(0, countOf(source("gui/TilesRenderer.java"), "strokeLine"), "corridors stay with the painter");
    }
}
