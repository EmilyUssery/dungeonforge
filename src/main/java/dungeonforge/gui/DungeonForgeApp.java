package dungeonforge.gui;

import dungeonforge.Main;
import dungeonforge.session.GameSession;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * WEEK 15 (US-12.5) -- the GUI's main(): build ONE model and hand it to both halves.
 *
 *   model       GameSession (the same facade the console uses)
 *   view model  GameViewModel, subscribed to the model's EventBus
 *   view        DungeonView + dungeon.fxml, which only reads the view model
 *   controllers PlayController (and ReplayController with --replay=FILE), which only drive the model
 *
 * Run it with   mvn javafx:run   (or run gui/Launcher from the IDE)
 * or replay the walkthrough with   mvn javafx:run -Djavafx.args="--replay=scripts/walkthrough15.txt"
 */
public class DungeonForgeApp extends Application {

    @Override
    public void start(Stage stage) throws IOException {
        Map<String, String> named = getParameters().getNamed();

        GameViewModel vm = new GameViewModel();
        GameSession session = GameSession.start(named.getOrDefault("name", "Adventurer"), vm);
        vm.watch(session);
        List<GameController> controllers = controllersFor(named, session);

        // FXMLLoader would normally call `new DungeonView()` itself. We give it a factory instead,
        // so the view is built with the view model and the controllers it needs.
        FXMLLoader loader = new FXMLLoader(DungeonForgeApp.class.getResource("dungeon.fxml"));
        loader.setControllerFactory(type -> new DungeonView(vm, controllers));
        Parent root = loader.load();

        Scene scene = new Scene(root, 1180, 780);
        scene.getStylesheets().add(DungeonForgeApp.class.getResource("dungeon.css").toExternalForm());
        stage.setTitle("DungeonForge " + Main.VERSION);
        stage.setScene(scene);
        // quitting ends the window, as it ends the console program
        vm.runningProperty().addListener((obs, was, now) -> { if (!now) stage.close(); });
        stage.show();
        root.requestFocus();
    }

    /** The controllers on offer: replay first only when --replay=FILE was given; play always. */
    static List<GameController> controllersFor(Map<String, String> named, GameSession session) {
        List<GameController> out = new ArrayList<>();
        String script = named.get("replay");
        if (script != null) {
            try {
                out.add(new ReplayController(session, ReplayController.readScript(Path.of(script))));
            } catch (IOException e) {
                throw new UncheckedIOException("Cannot read replay script " + script, e);
            }
        }
        out.add(new PlayController(session));
        return out;
    }

    public static void main(String[] args) { launch(args); }
}
