package dungeonforge.gui;

import dungeonforge.Main;
import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

/**
 * Week 15, Part 0: the environment check. If  mvn javafx:run  opens this window, JavaFX works
 * on your machine and every later story will too. US-12.4 replaces this whole file.
 */
public class DungeonForgeApp extends Application {

    @Override
    public void start(Stage stage) {
        Label line1 = new Label("DungeonForge " + Main.VERSION);
        Label line2 = new Label("JavaFX " + System.getProperty("javafx.runtime.version")
                + " on Java " + System.getProperty("java.version"));
        Label line3 = new Label("If you can read this, Part 0 is done. Close the window.");
        VBox root = new VBox(8, line1, line2, line3);
        root.setPadding(new Insets(24));
        stage.setTitle("DungeonForge - environment check");
        stage.setScene(new Scene(root));
        stage.show();
    }

    public static void main(String[] args) { launch(args); }
}
