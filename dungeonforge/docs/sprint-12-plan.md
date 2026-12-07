# Sprint 12 Plan — Week 15 — Tidy the Debt, Then Put a Window on It — SUPPLIED

**Epics:** E16, Debt · E17, A second view · **Patterns:** MVC as a compound of Observer,
Composite and Strategy (Head First Ch. 12)

> **Stories, acceptance criteria and sub-tasks are supplied.** Each sub-task is tagged `[AC3]`
> for the criterion it serves, and **each one names the file it belongs in.**
>
> **There is no new pattern this week.** MVC is three patterns you already built, working
> together. The first half of the sprint pays down debt the GUI would trip over; the second
> half builds the GUI, one pattern per story.

## Sprint Goal

> The same game, unchanged in its rules, can be played in the console or in a window with a
> map, the arrow keys and the mouse, and the window never touches the model directly.

## Capacity

| Sprint | Committed | Completed |
|---|---|---|
| Sprint 9 (Wk 12) | 10 | ____ |
| Sprint 10 (Wk 13) | 10 | ____ |
| Sprint 11 (Wk 14) | 11 | ____ |
| **Sprint 12 (Wk 15)** | **16** | ____ |

**Sixteen points against a capacity of about ten.** Week 15 has no new reading and no clinic,
so the lab gets those hours. If you run short, **US-12.6 is the story that moves**: the game is
complete and playable in the window at the end of US-12.5.

## Committed stories

| Issue | Story | Pattern | Points |
|---|---|---|---|
| US-12.1 | The map agrees with the compass | (debt) | 3 |
| US-12.2 | The small debts | (debt) | 2 |
| US-12.3 | The delve can be won | (debt) | 2 |
| US-12.4 | A model the view can watch | **Observer** | 3 |
| US-12.5 | The window is a composite | **Composite** | 3 |
| US-12.6 | The controller and the look are strategies | **Strategy** | 3 |

## Order

Strictly top to bottom. Each story is built on the one before, and the US-12.4 tests replay
`scripts/walkthrough15.txt`, which only wins on the dungeon US-12.1 produces.

> **Measure first.** Fill in `docs/evidence.week15.md` §1 on the starter *before* you write any
> code. A number without the command that produced it earns half marks.
>
> **Run the window early.** Part 0 is `mvn javafx:run`. If the environment-check window does
> not open on your machine, nothing after US-12.4 will either. Find out on Monday.

---

# US-12.1 — The map agrees with the compass · 3 pts

**As a** player, **I want** going east and then west to bring me back where I started,
**so that** I can find my way.

**As a** developer, **I want** every room to have a square on a grid, **so that** a map can draw
the level and the arrow keys will agree with it.

**Background you can verify.** `LevelGenerator.opposite()` has said `case "ease"` since Week 10,
so `opposite("east")` falls through to the default and every east door leads back **south**.
Week 10's test `everyDoorLeadsBothWays` checks that a door leads back *somehow*, and passes.
Separately, `RingGenerator` links every room `north` of the previous one in a circle, which no
flat map can draw.

### Acceptance criteria

| # | Criterion |
|---|---|
| AC1 | `opposite("east")` is `"west"`, and `opposite` of anything that is not a compass direction throws `IllegalArgumentException`. Every door leads back the opposite way. |
| AC2 | `Room` has `getX()`, `getY()`, `isPlaced()` and `placeAt(x, y)`. On every level the entrance is at (0, 0), every room is placed, and no two rooms share a square. |
| AC3 | `tryConnect(a, dir, b)` refuses unless `a` is placed and `b` ends up exactly one square from `a` in `dir`; an unplaced `b` is placed there only if nobody is standing on that square. `connect` is an instance method that throws `IllegalStateException` when the grid cannot hold the door. |
| AC4 | `RingGenerator` builds a closed loop round a rectangle: with 8 rooms every room has exactly two doors and eight steps bring you back to the start. With an odd count, one room hangs off the side as a dead end. |
| AC5 | `CaveGenerator`'s shortcuts pick a room and a direction and use `roomAt(x, y)` to find the neighbour. Week 10's `theCaveHookAddsEdgesBeyondASpanningTree` still passes. |
| AC6 | `scripts/compass.jsh` prints `wrong-way-back 0` and `undrawable 0`. |
| AC7 | Six new tests in `TidyUpTest.java`; the suite is 220/220. |

### Sub-tasks

| # | Sub-task | File |
|---|---|---|
| T1 | `[AC6]` Run evidence §1 on the starter: `compass.jsh`, then walk east and west in the console. | `docs/evidence.week15.md` |
| T2 | `[AC1]` Fix the `case "ease"`. Make the `default` throw instead of answering `"south"`. | `generate/LevelGenerator.java` |
| T3 | `[AC2]` Add `x`, `y`, `placed`, the three getters and `placeAt`. | `core/Room.java` |
| T4 | `[AC2]` Add a `Map<String, Room> cells` keyed `"x,y"`, a private `startGrid(level)` that clears it and places room 0 at (0, 0), and call it in `generate()` right after `createRooms`. Add `protected Room roomAt(int x, int y)` and `protected static int dx(String)`, `dy(String)` (east +1 x, south +1 y). | `generate/LevelGenerator.java` |
| T5 | `[AC3]` Rewrite `tryConnect` with the placement rule. Make `connect` an instance method that calls `tryConnect` and throws if it refuses. | `generate/LevelGenerator.java` |
| T6 | `[AC4]` Replace the circle of `north`s: `tall = (loop/2 + 3) / 2`, `wide = loop/2 + 2 - tall`; walk north `tall-1`, east `wide-1`, south `tall-1`, west `wide-1`; the last step closes the loop. With an odd count, `loop = n - 1` and the spare room goes `west` of room 0. | `generate/RingGenerator.java` |
| T7 | `[AC5]` In `addShortcuts`, replace "two random rooms" with "a random room, a random direction, and `roomAt` the square that way". | `generate/CaveGenerator.java` |
| T8 | `[AC7]` Add the six tests under a `US-12.1` heading. | `TidyUpTest.java` |
| T9 | `[AC6]` Run `compass.jsh` again. | — |

**Expect this.** The default dungeon changes from level 2 down, because the cave now spends its
dice differently. `walkthrough14.txt` no longer wins. `walkthrough15.txt` is written for the new
dungeon; it is in `scripts/` already and US-12.3 is the first story that needs it.

---

# US-12.2 — The small debts · 2 pts

**As a** console player, **I want** a prompt, honest monster numbers and a danger warning that
comes back, **so that** the text game is finished before it gets a second face.

### Acceptance criteria

| # | Criterion |
|---|---|
| AC1 | The console prints `session.prompt()` before every line it reads, and reads nothing after the session stops. The loop is `static void play(GameSession, BufferedReader, PrintStream)` in `Main`. |
| AC2 | `LegacyBestiaryAdapter.attackFrom` is `public static`. It ignores spaces and case, rounds down **once** (`count * (sides + 1) / 2 + bonus`), subtracts a `-` bonus, and never returns less than 1. |
| AC3 | Week 12's `diceExpressionsBecomeFlatAttackValues` expects `crypt_warden` 10 and `hoarfrost_elk` 6, with a comment saying the old numbers pinned the bug. |
| AC4 | `DamageMeter` warns once per dip below the line and re-arms when a hit arrives with the player above it. |
| AC5 | `Chest.totalValue()` is deleted. |
| AC6 | Seven new tests; the suite is 227/227. |

### Sub-tasks

| # | Sub-task | File |
|---|---|---|
| T1 | `[AC1][AC4]` Record evidence §2 on your US-12.1 tree. | `docs/evidence.week15.md` |
| T2 | `[AC1]` Move the read loop into `play(...)`, print the prompt with `out.print`, and call `play` from `main`. | `Main.java` |
| T3 | `[AC2]` Strip spaces with `replace(" ", "")`; find the bonus sign with `Math.max(e.indexOf('+', d), e.indexOf('-', d))`; parse the bonus *with* its sign; fix the rounding; make it `public static`. | `legacy/LegacyBestiaryAdapter.java` |
| T4 | `[AC3]` Change the two expected numbers and their messages. | `AdapterFacadeTest.java` |
| T5 | `[AC4]` On `DAMAGE_TAKEN`: above the line, set `haveWarned = false` and return; below it, warn only if `!haveWarned`. Remove the early `if (haveWarned) return;`. | `events/DamageMeter.java` |
| T6 | `[AC5]` Delete the method and its `@Deprecated`. | `items/Chest.java` |
| T7 | `[AC6]` Add the seven tests under a `US-12.2` heading. | `TidyUpTest.java` |

---

# US-12.3 — The delve can be won · 2 pts

**As a** player, **I want** opening the Tyrant's hoard to end the game in victory,
**so that** the dungeon has a way out.

**Background.** `DELVE_SURVIVED` has had two consumers and no publisher since Week 5.
`GameOverState` already has a message for a player who is alive at the end, and only `quit`
ever reaches it.

### Acceptance criteria

| # | Criterion |
|---|---|
| AC1 | `GameContext` has `isWon()` and `claimVictory(int treasure)`, which adds the treasure to the player's gold, publishes one `DELVE_SURVIVED` carrying `gold`, and moves to `GameOverState`. It does nothing if the player is dead, the game is already over or already won. |
| AC2 | `unlock` with a key that opens `BossRoomPopulator.HOARD_LOCK` calls `claimVictory` with the opened hoard's value. Opening any other lock does not win. |
| AC3 | `unlock` looks at the floor first and then the pack, so a hoard picked up while locked can still be opened. |
| AC4 | `GameOverState` says three different things: `=== VICTORY ===` when won, the existing "leave the dungeon" line when alive, and `=== YOU DIED ===` when dead. |
| AC5 | After victory, moving and `undo` are refused and nothing changes. |
| AC6 | `scripts/walkthrough15.txt` ends in victory on the default seed. |
| AC7 | Eight new tests; the suite is 235/235. |

### Sub-tasks

| # | Sub-task | File |
|---|---|---|
| T1 | `[AC1]` Record evidence §3 on your US-12.2 tree. | `docs/evidence.week15.md` |
| T2 | `[AC1]` Add `won`, `isWon()` and `claimVictory`. | `commands/GameContext.java` |
| T3 | `[AC2][AC3]` Search `room().getFloorItems()` and then `player().getInventory()`. After the "opens" message, `if (BossRoomPopulator.HOARD_LOCK.equals(k.opens())) ctx.claimVictory(target.getValue());`. | `commands/UnlockCommand.java` |
| T4 | `[AC4]` Check `ctx.isWon()` before `isAlive()`. | `states/GameOverState.java` |
| T5 | `[AC5]` No code: `GameOverState`'s verbs already exclude both. Confirm with the test. | — |
| T6 | `[AC7]` Add the eight tests under a `US-12.3` heading. | `TidyUpTest.java` |

---

# US-12.4 — A model the view can watch · 3 pts · **Observer**

**As a** developer, **I want** one object that turns the game into JavaFX properties,
**so that** a window can bind to it and never touch the model.

### Acceptance criteria

| # | Criterion |
|---|---|
| AC1 | `EventType.TURN_ENDED` exists. `GameSession.runLine` publishes exactly one, carrying `line`, after `syncState()`. `CombatLog` prints nothing for it. |
| AC2 | `GameSession`'s transcript recorder clears its formatter after each event, so an event that prints nothing adds nothing to the transcript. |
| AC3 | `gui/GameViewModel implements GameEventListener`. `watch(session)` pulls once; every `TURN_ENDED` pulls again, and nothing else does. It exposes read-only `title`, `location`, `mode`, `stats`, `gear`, `outcome` (`""`, `won`, `died`, `left`), `hp`, `maxHp`, `over`, `running`, `map` and `pack` properties, `hpFractionBinding()`, and unmodifiable `getLog()` and `getActions()` that return **the same object on every call**. |
| AC4 | `getLog()` equals `session.transcript()` line for line. |
| AC5 | `getActions()` is the state's verbs without the directions. |
| AC6 | `gui/MapSnapshot` is a record of the current level: one `Tile` per room (`x`, `y` shifted so the top-left is 0, `kind` MONSTER/STAIRS/LOOT/EMPTY, `here`, `seen`, `door` = the direction to type to walk there from here if the state allows it, else null, `monsterHealth`), one `Link` per corridor, and `here()`/`at(x, y)`. The view model only replaces `map` when the new snapshot is not equal to the old. |
| AC7 | `gui/PackNode` is a record tree built from `Item.children()` recursively, with `(wielded)` and `(worn)` marked. |
| AC8 | `GameViewModel`, `MapSnapshot` and `PackNode` contain no `runLine`, no `takeDamage`, no `.execute(` and no `javafx.scene`. |
| AC9 | The console transcript of `walkthrough15.txt` is byte-identical to the end of US-12.3. |
| AC10 | Twenty-two new tests in `MvcTest.java`; the suite is 257/257. |

### Sub-tasks

| # | Sub-task | File |
|---|---|---|
| T1 | `[AC2][AC9]` Record evidence §4 **before** any code, including the md5 of the console transcript. | `docs/evidence.week15.md` |
| T2 | `[AC1]` Add `TURN_ENDED` to the enum. | `events/EventType.java` |
| T3 | `[AC1]` Publish it as the last line of `runLine`. | `session/GameSession.java` |
| T4 | `[AC2]` Add `formatter.clear();` in `TranscriptRecorder.onEvent`. | `session/GameSession.java` |
| T5 | `[AC6]` Write the records and `MapSnapshot.of(level, current, seen, allowedVerbs)`. Count each corridor once, from the room whose id sorts first; skip `down`. | `gui/MapSnapshot.java` |
| T6 | `[AC7]` Write `PackNode.of(player)` and a private recursive `nodeFor(item, mark)`. | `gui/PackNode.java` |
| T7 | `[AC3][AC4][AC5]` Write the view model. Keep `ReadOnly*Wrapper`s private and hand out `getReadOnlyProperty()`. Build each unmodifiable list **once**, as a field. Format log lines with a private `CombatLog(1)`, cleared after each event. Remember rooms the player has stood in, in an identity set. | `gui/GameViewModel.java` |
| T8 | `[AC9]` Run the md5 again. | — |
| T9 | `[AC10]` Add the twenty-two tests under a `US-12.4` heading. | `MvcTest.java` |

---

# US-12.5 — The window is a composite · 3 pts · **Composite**

**As a** player, **I want** a window with a map I can move around with the arrow keys or the
mouse, **so that** I do not have to type to play.

### Acceptance criteria

| # | Criterion |
|---|---|
| AC1 | `resources/dungeonforge/gui/dungeon.fxml` is one `BorderPane` with `top`, `center`, `right` and `bottom` filled and `fx:controller="dungeonforge.gui.DungeonView"`. Every `fx:id` names an `@FXML` field of a type that can hold that node, every `@FXML` field is named by an `fx:id`, every `onAction="#x"` names an `@FXML` method, and no `fx:id` is `location` or `resources`. |
| AC2 | `DungeonView` binds the labels and the health bar to the view model, redraws the map canvas when `map` changes or the window is resized, rebuilds the action buttons when the actions change, and rebuilds the pack `TreeView` from `PackNode`. *(Checked by eye: evidence §5.)* |
| AC3 | `PlayController.submit(line)` runs the line through the session, trimmed, and ignores blank lines and anything after the game stops. `keyPressed(KeyCode)` turns the arrows and WASD into `north`/`south`/`east`/`west`, PgDn and X into `down`, Space `attack`, L `look`, T `take`, U `undo`, Q `quests`, and returns false for any other key. |
| AC4 | Keys reach the controller from anywhere in the window except the command box; Esc in the box returns to the map. *(Checked by eye.)* |
| AC5 | `MapPainter.frameFor` and `tileAt` agree: the centre of every square finds that square at any window size. Clicking a square whose `door` is set submits that direction. |
| AC6 | `DungeonView` and `MapPainter` contain no `GameSession`, `runLine`, `getPlayer`, `getContext` or `dungeonforge.core`. |
| AC7 | No class in `gui` extends `AbstractCommand` or implements `Command`. |
| AC8 | `DungeonForgeApp.start` calls `GameSession.start` once, creates one `GameViewModel`, and gives `FXMLLoader` a controller factory. `gui/Launcher` runs it from an IDE. `mvn javafx:run` opens the window. |
| AC9 | Fifteen new tests; the suite is 272/272. |

### Sub-tasks

| # | Sub-task | File |
|---|---|---|
| T1 | `[AC1]` Write the layout: header box at the top, map holder (`Pane` + `Canvas`) and key-help label in the centre, log `ListView` and pack `TreeView` on the right, action `FlowPane` and command row at the bottom. | `resources/dungeonforge/gui/dungeon.fxml` |
| T2 | `[AC2]` Looks only. | `resources/dungeonforge/gui/dungeon.css` |
| T3 | `[AC3]` Write the key map and the two methods. | `gui/PlayController.java` |
| T4 | `[AC5]` Write `Frame`, `frameFor`, `tileAt` and `paint`: corridors first, then each square with a glyph (`@ ? ! > $ .`), the door you can click outlined, a health bar under a fight. | `gui/MapPainter.java` |
| T5 | `[AC5]` Theme colours. | `gui/Palette.java` |
| T6 | `[AC2][AC4][AC5]` Write the `@FXML` fields, the constructor `(GameViewModel, PlayController)`, and `initialize()`: bindings, the canvas size bound to its holder, a key **event filter** on the root, the canvas click handler, the pack tree, the action buttons. | `gui/DungeonView.java` |
| T7 | `[AC8]` Replace the environment check: build the session and view model, then `FXMLLoader` with `setControllerFactory(type -> new DungeonView(vm, controller))`, the CSS, and close the stage when `running` goes false. | `gui/DungeonForgeApp.java` |
| T8 | `[AC8]` A `main` that calls `Application.launch(DungeonForgeApp.class, args)`. | `gui/Launcher.java` |
| T9 | `[AC9]` Add the fifteen tests under a `US-12.5` heading. | `MvcTest.java` |
| T10 | `[AC2][AC4]` Play the first ten moves of `walkthrough15.txt` with the keyboard and the mouse; record evidence §5. | `docs/evidence.week15.md` |

---

# US-12.6 — The controller and the look are strategies · 3 pts · **Strategy**

**As a** player, **I want** to watch a recorded game and take over halfway, and to choose how the
map is drawn, **so that** I can see the same game played and shown more than one way.

**As a** developer, **I want** the view to hold its controller and its renderer as interfaces,
**so that** neither swap touches the view's code.

### Acceptance criteria

| # | Criterion |
|---|---|
| AC1 | `gui/GameController` is an interface with `submit(String)`, `keyPressed(KeyCode)`, `keyHelp()` and `name()`. `PlayController` implements it and is named `play`. |
| AC2 | `gui/ReplayController` (named `replay`) plays a script one line per `step()`. `submit` ignores what was typed and steps; Space, Right, Enter and N step; other keys return false. `step()` returns false once the script or the game has ended. `readScript(Path)` skips blank and `#` lines. |
| AC3 | `DungeonView`'s constructor is `(GameViewModel, List<GameController>)`. The first controller starts in charge; a toolbar of toggle buttons hands over to any of them at run time and updates the key help. `DungeonView` never names `PlayController` or `ReplayController`. |
| AC4 | `DungeonForgeApp.controllersFor(named, session)` returns `[play]`, or `[replay, play]` when `--replay=<file>` is given. Both drive the same session. |
| AC5 | `gui/TileRenderer` has `drawTile(...)`, `name()` and `reveals(tile)` (default true). `MapPainter` draws the corridors and hands each square to its renderer; it draws no glyph itself. US-12.5's square drawing moves into `TilesRenderer` unchanged. `AsciiRenderer` draws glyphs only. |
| AC6 | `FogOfWarRenderer(TileRenderer inner)` reveals only the square you are on, squares you have stood in, and door squares, and draws them with `inner`. Corridors to hidden squares are not drawn. The toolbar offers `tiles`, `ascii` and `fog(tiles)`. |
| AC7 | Replaying `walkthrough15.txt` to the end wins, and the view model's log equals the transcript. A `PlayController` on the same session can carry on from any point of a replay. |
| AC8 | Ten new tests; the suite is 282/282. `bash scripts/verify_wk15.sh` → `55 / 55`. |

### Sub-tasks

| # | Sub-task | File |
|---|---|---|
| T1 | `[AC1]` Write the interface. | `gui/GameController.java` |
| T2 | `[AC1]` `implements GameController`, `@Override` on the four methods, add `name()`. | `gui/PlayController.java` |
| T3 | `[AC2]` Write the replay controller. | `gui/ReplayController.java` |
| T4 | `[AC5]` Write the interface. | `gui/TileRenderer.java` |
| T5 | `[AC5]` **Move** `drawTile` out of `MapPainter` into this class, unchanged except for `public` and `@Override`. | `gui/TilesRenderer.java` |
| T6 | `[AC5][AC6]` Give `MapPainter` a `renderer` field with a setter; skip corridors and squares the renderer does not reveal; call `renderer.drawTile`. Delete the old private `drawTile` and the imports only it used. | `gui/MapPainter.java` |
| T7 | `[AC5]` Write the glyph-only renderer. | `gui/AsciiRenderer.java` |
| T8 | `[AC6]` Write the wrapper. | `gui/FogOfWarRenderer.java` |
| T9 | `[AC3]` Add `<HBox fx:id="rendererButtons"/>` and `<HBox fx:id="controllerButtons"/>` in a row above the key help. | `resources/dungeonforge/gui/dungeon.fxml` |
| T10 | `[AC3][AC6]` Change the constructor; keep a `List<GameController>` and a current one; build the two toggle groups in `showToolbar()`; `use(controller)` swaps and updates the key help. | `gui/DungeonView.java` |
| T11 | `[AC4]` Add `controllersFor` and use it in `start`. | `gui/DungeonForgeApp.java` |
| T12 | `[AC8]` Add the ten tests under a `US-12.6` heading. | `MvcTest.java` |
| T13 | `[AC7]` `mvn javafx:run -Djavafx.args="--replay=scripts/walkthrough15.txt"`: press Space sixty times, switch to `fog(tiles)`, switch to `play`, finish the game yourself. Record evidence §6. | `docs/evidence.week15.md` |

---

## Definition of Done for the sprint

- `mvn test` → 282/282.
- `bash scripts/verify_wk15.sh` → `55 / 55`.
- `mvn javafx:run` opens the game, and you have won it once in the window.
- `docs/evidence.week15.md` complete, every number with its command.
- One commit per story at least, each message starting with the story id.
