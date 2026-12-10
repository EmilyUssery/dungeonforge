package dungeonforge.gui;

import javafx.scene.input.KeyCode;

/**
 * WEEK 15 (US-12.6) -- the C in MVC, as a Strategy.
 *
 * The view holds a list of these and never knows which one it has. A PlayController runs what
 * the player types; a ReplayController plays a script. Both drive the same GameSession, so the
 * player can take over a replay halfway through.
 */
public interface GameController {

    /** A short name for the controller picker, e.g. "play" or "replay". */
    String name();

    /** The text box was submitted (Enter or the Send button). */
    void submit(String line);

    /** One line telling the player which keys do what under this controller. */
    String keyHelp();

    /** A key was pressed on the window. Returns true when this controller used it. */
    boolean keyPressed(KeyCode key);
}
