package dungeonforge.gui;

import dungeonforge.commands.GameContext;
import dungeonforge.core.DungeonLevel;
import dungeonforge.core.Player;
import dungeonforge.events.CombatLog;
import dungeonforge.events.EventType;
import dungeonforge.events.GameEvent;
import dungeonforge.events.GameEventListener;
import dungeonforge.session.GameSession;
import javafx.beans.binding.Bindings;
import javafx.beans.binding.DoubleBinding;
import javafx.beans.property.ReadOnlyBooleanProperty;
import javafx.beans.property.ReadOnlyBooleanWrapper;
import javafx.beans.property.ReadOnlyIntegerProperty;
import javafx.beans.property.ReadOnlyIntegerWrapper;
import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringProperty;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * WEEK 15 (US-12.4) -- MVC: the model's face, made watchable.
 *
 * This is an Observer (Week 5) on the EventBus, and it is also observable itself: every piece
 * of state the window shows is a JavaFX property or an observable list. The window binds to
 * these and never asks the game anything.
 *
 * Two rules keep it honest:
 *  - It only READS the game. Commands go through a controller, never through here.
 *  - It PULLS the state once per turn, on TURN_ENDED, instead of trusting each event. Undo
 *    restores hit points without publishing anything; pulling catches that, and a fight that
 *    publishes ten events still costs one refresh.
 *
 * The log is the one thing pushed event by event, formatted by the same CombatLog the
 * transcript uses, so the window and the console say exactly the same lines.
 */
public class GameViewModel implements GameEventListener {

    private GameSession session;
    private int refreshes;

    private final CombatLog formatter = new CombatLog(1);
    private final Set<String> seen = new HashSet<>();   // ids of rooms the player has stood in

    private final ReadOnlyIntegerWrapper hp = new ReadOnlyIntegerWrapper(this, "hp", 0);
    private final ReadOnlyIntegerWrapper maxHp = new ReadOnlyIntegerWrapper(this, "maxHp", 0);
    private final ReadOnlyStringWrapper mode = new ReadOnlyStringWrapper(this, "mode", "");
    private final ReadOnlyStringWrapper title = new ReadOnlyStringWrapper(this, "title", "");
    private final ReadOnlyStringWrapper location = new ReadOnlyStringWrapper(this, "location", "");
    private final ReadOnlyStringWrapper stats = new ReadOnlyStringWrapper(this, "stats", "");
    private final ReadOnlyStringWrapper gear = new ReadOnlyStringWrapper(this, "gear", "");
    private final ReadOnlyStringWrapper outcome = new ReadOnlyStringWrapper(this, "outcome", "");
    private final ReadOnlyBooleanWrapper over = new ReadOnlyBooleanWrapper(this, "over", false);
    private final ReadOnlyBooleanWrapper running = new ReadOnlyBooleanWrapper(this, "running", true);
    private final ReadOnlyObjectWrapper<MapSnapshot> map = new ReadOnlyObjectWrapper<>(this, "map");
    private final ReadOnlyObjectWrapper<PackNode> pack = new ReadOnlyObjectWrapper<>(this, "pack");

    private final DoubleBinding hpFraction = Bindings.createDoubleBinding(
            () -> maxHp.get() == 0 ? 0.0 : (double) hp.get() / maxHp.get(), hp, maxHp);

    // The writable lists stay private. The read-only wrappers are made ONCE and kept in fields:
    // an unmodifiable wrapper only holds its listeners weakly, so a wrapper made fresh on every
    // call would be garbage-collected and its listeners would go deaf.
    private final ObservableList<String> log = FXCollections.observableArrayList();
    private final ObservableList<String> actions = FXCollections.observableArrayList();
    private final ObservableList<String> logView = FXCollections.unmodifiableObservableList(log);
    private final ObservableList<String> actionsView = FXCollections.unmodifiableObservableList(actions);

    private static final List<String> DIRECTIONS = List.of("north", "south", "east", "west", "down");

    /** Starts reading this game. Call it right after GameSession.start(name, thisViewModel). */
    public void watch(GameSession session) {
        this.session = session;
        refresh();
    }

    // ------------------------------------------------------------------ Observer

    @Override
    public void onEvent(GameEvent event) {
        formatter.onEvent(event);
        List<String> lines = formatter.getLines();
        if (!lines.isEmpty()) {
            log.add(lines.get(lines.size() - 1));
            formatter.clear();
        }
        if (event.getType() == EventType.TURN_ENDED && session != null) refresh();
    }

    /** Pulls everything the window shows from the game. Properties only notify when a value changes. */
    private void refresh() {
        refreshes++;
        GameContext ctx = session.getContext();
        Player player = session.getPlayer();
        seen.add(ctx.getCurrentRoom().getId());

        maxHp.set(player.getMaxHp());
        hp.set(player.getHp());
        mode.set(ctx.getState().name());
        DungeonLevel level = ctx.getWorld().levelContaining(ctx.getCurrentRoom());
        title.set("DungeonForge -- " + player.getName());
        location.set("Level " + level.getDepth() + ": " + level.getThemeName() + "  (" + ctx.getCurrentRoom().getId() + ")");
        stats.set("Gold " + player.getGold() + "   XP " + player.getXp() + "   ATK " + player.getAttackPower()
                + "   DEF " + player.getDefense());
        gear.set("Wielding: " + (player.getEquippedWeapon() == null ? "nothing" : player.getEquippedWeapon().getName())
                + "   Wearing: " + (player.getWornArmor() == null ? "nothing" : player.getWornArmor().getName()));

        List<String> verbs = new ArrayList<>(ctx.allowedVerbs());
        verbs.removeAll(DIRECTIONS);
        if (!verbs.equals(actions)) actions.setAll(verbs);

        MapSnapshot nextMap = MapSnapshot.of(ctx, seen);
        if (!Objects.equals(nextMap, map.get())) map.set(nextMap);
        PackNode nextPack = PackNode.of(player);
        if (!Objects.equals(nextPack, pack.get())) pack.set(nextPack);

        boolean ended = ctx.getState().isTerminal() || !session.isRunning();
        over.set(ended);
        if (!ended) outcome.set("");
        else if (ctx.isWon()) outcome.set("won");
        else if (!player.isAlive()) outcome.set("died");
        else outcome.set("left");
        running.set(session.isRunning());
    }

    // ------------------------------------------------------------------ read-only face

    public int refreshCount()                          { return refreshes; }
    public ReadOnlyIntegerProperty hpProperty()        { return hp.getReadOnlyProperty(); }
    public ReadOnlyIntegerProperty maxHpProperty()     { return maxHp.getReadOnlyProperty(); }
    public DoubleBinding hpFractionBinding()           { return hpFraction; }
    public ReadOnlyStringProperty modeProperty()       { return mode.getReadOnlyProperty(); }
    public ReadOnlyStringProperty titleProperty()      { return title.getReadOnlyProperty(); }
    public ReadOnlyStringProperty locationProperty()   { return location.getReadOnlyProperty(); }
    public ReadOnlyStringProperty statsProperty()      { return stats.getReadOnlyProperty(); }
    public ReadOnlyStringProperty gearProperty()       { return gear.getReadOnlyProperty(); }
    public ReadOnlyStringProperty outcomeProperty()    { return outcome.getReadOnlyProperty(); }
    public ReadOnlyBooleanProperty overProperty()      { return over.getReadOnlyProperty(); }
    public ReadOnlyBooleanProperty runningProperty()   { return running.getReadOnlyProperty(); }
    public ReadOnlyObjectProperty<MapSnapshot> mapProperty() { return map.getReadOnlyProperty(); }
    public ReadOnlyObjectProperty<PackNode> packProperty()   { return pack.getReadOnlyProperty(); }
    public ObservableList<String> getLog()             { return logView; }
    public ObservableList<String> getActions()         { return actionsView; }
}
