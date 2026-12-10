package dungeonforge.gui;

import dungeonforge.session.GameSession;
import javafx.scene.input.KeyCode;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * WEEK 15 (US-12.6) -- a controller that plays a script, one line per step.
 *
 * Whatever is typed, the next scripted line runs instead, so typing "quit" during a replay quits
 * nothing. Space, Enter, the right arrow or N step forward. It drives the same session as the
 * PlayController, which is why switching controllers halfway just works.
 */
public class ReplayController implements GameController {

    private static final Set<KeyCode> NEXT = Set.of(KeyCode.SPACE, KeyCode.ENTER, KeyCode.RIGHT, KeyCode.N);

    private final GameSession session;
    private final List<String> script;
    private int played;

    public ReplayController(GameSession session, List<String> script) {
        this.session = session;
        this.script = List.copyOf(script);
    }

    /** The lines of a walkthrough file, skipping blank lines and # comments. */
    public static List<String> readScript(Path file) throws IOException {
        List<String> lines = new ArrayList<>();
        for (String line : Files.readAllLines(file)) if (!line.isBlank() && !line.trim().startsWith("#")) lines.add(line.trim());
        return lines;
    }

    @Override public String name() { return "replay"; }

    @Override
    public String keyHelp() {
        return "Replay: Space, Enter, Right or N plays the next line (" + played + "/" + script.size()
                + ").  Switch to 'play' to take over.";
    }

    /** Runs the next scripted line. False when the script is over or the game has stopped. */
    public boolean step() {
        if (played >= script.size() || !session.isRunning()) return false;
        session.runLine(script.get(played++));
        return true;
    }

    /** How many scripted lines have run. */
    public int played() { return played; }

    @Override
    public void submit(String line) { step(); }   // the typed text is ignored on purpose

    @Override
    public boolean keyPressed(KeyCode key) {
        if (!NEXT.contains(key)) return false;
        step();
        return true;
    }
}
