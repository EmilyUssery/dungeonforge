package dungeonforge.gui;

import javafx.application.Application;

/**
 * WEEK 15 (US-12.5) -- run this from the IDE.
 *
 * Starting a class that extends Application directly makes Java check for the JavaFX modules
 * and stop with "JavaFX runtime components are missing" when they are only on the classpath.
 * A plain main() in a class that does NOT extend Application skips that check.
 */
public final class Launcher {
    private Launcher() { }

    public static void main(String[] args) {
        Application.launch(DungeonForgeApp.class, args);
    }
}
