package dungeonforge.gui;

import javafx.application.Platform;
import javafx.beans.binding.Bindings;
import javafx.collections.ListChangeListener;
import javafx.fxml.FXML;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.control.TreeItem;
import javafx.scene.control.TreeView;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.VBox;

import java.util.List;
import java.util.Set;

/**
 * WEEK 15 (US-12.5, US-12.6) -- the V in MVC: the code behind dungeon.fxml.
 *
 * It knows exactly two things: the GameViewModel, which it binds to and only reads, and a list
 * of GameControllers, which it hands every click, key and typed line to. It never sees the game
 * itself, and it never knows WHICH controller it has -- only the interface. The look of the map
 * is a TileRenderer, swapped the same way.
 *
 * FXMLLoader creates the widgets, fills the @FXML fields, then calls initialize(). The app's
 * controller factory builds this class, so it gets its two collaborators through the constructor.
 */
public class DungeonView {

    // ---- header
    @FXML private VBox header;
    @FXML private Label titleLabel;
    @FXML private Label locationLabel;
    @FXML private Label modeLabel;
    @FXML private Label outcomeLabel;
    @FXML private ProgressBar hpBar;
    @FXML private Label hpLabel;
    @FXML private Label statsLabel;
    @FXML private Label gearLabel;
    // ---- centre: toolbars, map, key help
    @FXML private HBox rendererButtons;
    @FXML private HBox controllerButtons;
    @FXML private Pane mapPane;
    @FXML private Canvas mapCanvas;
    @FXML private Label keyHelpLabel;
    // ---- right: log and pack
    @FXML private VBox sidePanel;
    @FXML private ListView<String> logList;
    @FXML private TreeView<String> packTree;
    // ---- bottom: actions and the command line
    @FXML private FlowPane actionBar;
    @FXML private TextField commandField;
    @FXML private Button sendButton;
    @FXML private Button stepButton;

    /** Verbs that need a word after them: a click puts the verb in the text box instead of running it. */
    private static final Set<String> NEEDS_A_WORD =
            Set.of("take", "drop", "use", "equip", "unlock", "enchant", "disenchant");

    private final GameViewModel vm;
    private final List<GameController> controllers;
    private final List<TileRenderer> looks;
    private GameController current;
    private MapPainter painter;

    public DungeonView(GameViewModel vm, List<GameController> controllers) {
        this.vm = vm;
        this.controllers = List.copyOf(controllers);
        this.current = this.controllers.get(0);          // the first controller starts in charge
        this.looks = List.of(new TilesRenderer(), new AsciiRenderer(), new FogOfWarRenderer(new TilesRenderer()));
    }

    /** Called by FXMLLoader once every @FXML field is filled. All the wiring is here. */
    @FXML
    private void initialize() {
        // --- bindings: the header follows the view model by itself
        titleLabel.textProperty().bind(vm.titleProperty());
        locationLabel.textProperty().bind(vm.locationProperty());
        modeLabel.textProperty().bind(vm.modeProperty());
        statsLabel.textProperty().bind(vm.statsProperty());
        gearLabel.textProperty().bind(vm.gearProperty());
        hpBar.progressProperty().bind(vm.hpFractionBinding());
        hpLabel.textProperty().bind(Bindings.concat("HP ", vm.hpProperty(), "/", vm.maxHpProperty()));
        outcomeLabel.textProperty().bind(Bindings.createStringBinding(() -> switch (vm.outcomeProperty().get()) {
            case "won"  -> "VICTORY! The hoard is yours.";
            case "died" -> "You died.";
            case "left" -> "You left the dungeon.";
            default     -> "";
        }, vm.outcomeProperty()));
        commandField.disableProperty().bind(vm.overProperty());
        sendButton.disableProperty().bind(vm.overProperty());

        // --- the log: the same lines as the console, newest at the bottom
        logList.setItems(vm.getLog());
        vm.getLog().addListener((ListChangeListener<String>) c -> logList.scrollTo(vm.getLog().size() - 1));
        logList.scrollTo(vm.getLog().size() - 1);

        // --- the pack tree, rebuilt from PackNode whenever it changes
        vm.packProperty().addListener((obs, was, now) -> showPack(now));
        showPack(vm.packProperty().get());

        // --- one button per verb the current State allows
        vm.getActions().addListener((ListChangeListener<String>) c -> showActions());
        showActions();

        // --- the map: the canvas is as big as its holder; repaint on change or resize
        painter = new MapPainter(mapCanvas);
        painter.setRenderer(looks.get(0));
        mapCanvas.widthProperty().bind(mapPane.widthProperty());
        mapCanvas.heightProperty().bind(mapPane.heightProperty());
        mapCanvas.widthProperty().addListener((obs, was, now) -> repaint());
        mapCanvas.heightProperty().addListener((obs, was, now) -> repaint());
        vm.mapProperty().addListener((obs, was, now) -> repaint());
        mapCanvas.setOnMouseClicked(this::onMapClicked);

        // --- the two toolbars: which look, and who is in charge
        showToolbar();

        // --- keys: Esc in the text box goes back to the map; every other key goes to the controller
        commandField.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.ESCAPE) { mapPane.requestFocus(); e.consume(); }
        });
        mapPane.sceneProperty().addListener((obs, was, scene) -> {
            if (scene == null) return;
            listenForKeys(scene);
            // JavaFX gives the first focus to the first text box it finds. Start on the map
            // instead, so the arrow keys walk at once instead of typing into the box.
            Platform.runLater(mapPane::requestFocus);
        });
        mapPane.setOnMousePressed(e -> mapPane.requestFocus());
        repaint();
    }

    // ------------------------------------------------------------------ handlers named in the FXML

    @FXML
    private void onSend() {
        String line = commandField.getText();
        commandField.clear();
        current.submit(line);
        updateKeyHelp();
    }

    @FXML
    private void onStep() {
        current.submit("");
        updateKeyHelp();
    }

    // ------------------------------------------------------------------ helpers

    /** A filter on the whole window: it sees each key before any control does. */
    private void listenForKeys(Scene scene) {
        scene.addEventFilter(KeyEvent.KEY_PRESSED, e -> {
            if (commandField.isFocused()) return;          // typing in the box is typing, not walking
            if (current.keyPressed(e.getCode())) {
                e.consume();
                updateKeyHelp();
            }
        });
    }

    private void onMapClicked(MouseEvent e) {
        MapSnapshot.Tile t = MapPainter.tileAt(vm.mapProperty().get(), mapCanvas.getWidth(), mapCanvas.getHeight(),
                e.getX(), e.getY());
        if (t != null && t.door() != null) current.submit(t.door());
        mapPane.requestFocus();
        updateKeyHelp();
    }

    private void showToolbar() {
        ToggleGroup lookGroup = new ToggleGroup();
        for (TileRenderer look : looks) {
            ToggleButton b = new ToggleButton(look.name());
            b.setToggleGroup(lookGroup);
            b.setFocusTraversable(false);
            b.setOnAction(e -> { painter.setRenderer(look); repaint(); b.setSelected(true); });
            rendererButtons.getChildren().add(b);
            if (look == looks.get(0)) b.setSelected(true);
        }
        ToggleGroup whoGroup = new ToggleGroup();
        for (GameController c : controllers) {
            ToggleButton b = new ToggleButton(c.name());
            b.setToggleGroup(whoGroup);
            b.setFocusTraversable(false);
            b.setOnAction(e -> { use(c); b.setSelected(true); });
            controllerButtons.getChildren().add(b);
            if (c == current) b.setSelected(true);
        }
        stepButton.setVisible(controllers.size() > 1);
        stepButton.setManaged(controllers.size() > 1);
        updateKeyHelp();
    }

    /** Hands the game to another controller. Same session, new hands. */
    private void use(GameController next) {
        current = next;
        updateKeyHelp();
        mapPane.requestFocus();
    }

    private void updateKeyHelp() {
        keyHelpLabel.setText("[" + current.name() + "]  " + current.keyHelp());
    }

    private void repaint() {
        painter.paint(vm.mapProperty().get());
    }

    private void showPack(PackNode root) {
        if (root == null) { packTree.setRoot(null); return; }
        TreeItem<String> item = toTreeItem(root);
        item.setExpanded(true);
        packTree.setRoot(item);
    }

    private static TreeItem<String> toTreeItem(PackNode node) {
        TreeItem<String> item = new TreeItem<>(node.label());
        for (PackNode child : node.children()) item.getChildren().add(toTreeItem(child));
        return item;
    }

    private void showActions() {
        actionBar.getChildren().clear();
        for (String verb : vm.getActions()) {
            Button b = new Button(verb);
            b.setFocusTraversable(false);
            b.setOnAction(e -> {
                if (NEEDS_A_WORD.contains(verb)) {
                    commandField.setText(verb + " ");
                    commandField.requestFocus();
                    commandField.positionCaret(commandField.getText().length());
                } else {
                    current.submit(verb);
                    updateKeyHelp();
                }
            });
            actionBar.getChildren().add(b);
        }
    }
}
