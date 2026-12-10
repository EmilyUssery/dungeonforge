package dungeonforge.gui;

import dungeonforge.session.GameSession;
import javafx.scene.input.KeyCode;

import java.util.Map;

/**
 * WEEK 15 (US-12.5) -- the controller that lets a person play.
 *
 * It turns input into the SAME words the console uses and hands them to GameSession.runLine().
 * The GUI adds no command of its own: an arrow key is just a quicker way to type "north".
 */
public class PlayController implements GameController {

    /** Arrows and WASD, each mapped to a word the console already knows. */
    private static final Map<KeyCode, String> KEYS = Map.ofEntries(
            Map.entry(KeyCode.UP, "north"),     Map.entry(KeyCode.W, "north"),
            Map.entry(KeyCode.DOWN, "south"),   Map.entry(KeyCode.S, "south"),
            Map.entry(KeyCode.LEFT, "west"),    Map.entry(KeyCode.A, "west"),
            Map.entry(KeyCode.RIGHT, "east"),   Map.entry(KeyCode.D, "east"),
            Map.entry(KeyCode.PAGE_DOWN, "down"), Map.entry(KeyCode.X, "down"),
            Map.entry(KeyCode.SPACE, "attack"), Map.entry(KeyCode.L, "look"),
            Map.entry(KeyCode.T, "take"),       Map.entry(KeyCode.U, "undo"),
            Map.entry(KeyCode.Q, "quests"));

    private final GameSession session;

    public PlayController(GameSession session) { this.session = session; }

    @Override public String name() { return "play"; }

    @Override
    public String keyHelp() {
        return "Arrows/WASD move   X or PgDn down   Space attack   L look   T take   U undo   Q quests   "
                + "or click a lit square";
    }

    @Override
    public void submit(String line) {
        if (line == null || line.isBlank() || !session.isRunning()) return;
        session.runLine(line.trim());
    }

    @Override
    public boolean keyPressed(KeyCode key) {
        String word = KEYS.get(key);
        if (word == null) return false;
        submit(word);
        return true;
    }
}
