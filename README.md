# DungeonForge

CIS-18 semester project — a turn-based dungeon crawler built one design pattern at a time.

Textbook: Freeman & Robson, *Head First Design Patterns*, 2nd ed.

## Status

**Week 15 — v0.15.0.** The same game now has **two interfaces**: the text console and a
**JavaFX window** (MVC). The window shows a map you can walk with the arrow keys, WASD or the
mouse, your health and stats, the log, your pack as a tree, and one button per action. It can
also replay a recorded game and let you take over halfway. The dungeon can now be won (unlock
the Tyrant's hoard), every door leads back the way you came, and every level can be drawn on a
grid. 282 tests, green on every PR.

## Run it

```bash
mvn test                                       # 282 tests, should be green
mvn javafx:run                                 # play in the window (Week 15)
mvn exec:java                                  # play in the console (type 'help')
mvn exec:java -Dexec.args="--seed=42"          # same seed = same dungeon
mvn exec:java -Dexec.args="--script=demo.txt"  # replay a recorded session
mvn exec:java -Dexec.args="--report"           # level-invariant report, then exit
```

Watch the winning walkthrough in the window (Space, Enter, Right or N plays the next line;
click `play` to take over). On Windows PowerShell keep the quotes round the whole `-D` part:

```bash
mvn javafx:run "-Djavafx.args=--replay=scripts/walkthrough15.txt"
```

From an IDE, run `dungeonforge.gui.Launcher` (not `DungeonForgeApp` directly).

Requires **JDK 21**.

## Project process

| Thing | Where |
|---|---|
| Definition of Done | `docs/definition-of-done.md` |
| Product backlog | `docs/backlog.md` and GitHub Issues |
| Sprint plans | `docs/sprint-00-plan.md` … `docs/sprint-09-plan.md` |
| Evidence, one per pattern week | `docs/evidence*.md` |
| Pattern clinics | `docs/*-clinic.md` |
| UML, one per pattern week | `docs/diagrams/` (Mermaid) |
| Board | GitHub Projects |
| Retrospectives | `docs/retro` |

> Through Week 5 the Agile artifacts are **supplied**, and your job is to run the sprint and
> read them critically. You write your first user stories in Week 6, once you have read
> about fifteen good ones.

### Branch naming

```
week-NN-pattern     pattern work        e.g. week-03-singleton
feature/<name>      a capability
fix/<name>          a defect
chore/<name>        build, CI, tooling
docs/<name>         documentation
```

### Commit messages

[Conventional Commits](https://www.conventionalcommits.org/): `feat:` `fix:` `docs:`
`test:` `refactor:` `chore:`

### The weekly loop

1. Pull the top story off the Sprint Backlog
2. `git switch -c week-NN-pattern` (or one `feature/` branch per story)
3. Build it in small commits
4. Open a PR — the template *is* the Definition of Done
5. Wait for CI to go green
6. Self-review, merge, tag
7. Retro

## Pattern map

Filled in as the semester goes. By Week 16 this table is the portfolio piece.

| Week | Pattern | Where it lives | Why it fits |
|---|---|---|---|
| 3 | Singleton | `config/GameConfig`, `config/RandomSource` | One set of settings and one seeded dice roller for the whole game, so the same seed always builds the same dungeon. |
| 4 | Factory Method / Abstract Factory | `factory/MonsterFactory`, `factory/RoomPopulator` (+ Standard/Treasure/Boss), `factory/ThemeKit` (+ Crypt/Forge/Frost/Swamp/Winterfell), `ThemeRegistry` | Monsters come from data, not `new`; each room type decides what it holds; each theme builds a matching family of monsters, loot and flavour. |
| 5 | Strategy / Observer | `behavior/CombatStrategy` (+ Aggressive, Ranged, Skittish, Healer, Trickster…); `events/EventBus` + `GameEventListener` (QuestTracker, AchievementSystem, CombatLog, DamageMeter, StatisticsCollector, ConsolePrinter) | A monster's tactics can be swapped at runtime; quests and achievements react to combat without combat knowing they exist. |
| 7 | Command (+ Memento, Null Object) | `commands/Command`, `AbstractCommand`, the concrete commands, `MacroCommand`, `CommandParser`; `TurnSnapshot` + `CommandHistory`; `NoCommand` | Every action is an object, which makes undo, the `loot` macro, the Hourglass and `--script` replay possible. |
| 8 | State | `states/MonsterState` (Idle, Hunting, Enraged, Fleeing, Dead); `states/GameState` (Exploring, Combat, Inventory, GameOver) | A monster's lifecycle and the game's mode are objects; the mode decides which verbs are legal, so no command needs its own "are we fighting?" check. |
| 9 | Decorator | `items/Weapon`, `BasicWeapon`, `WeaponDecorator` (+ Flaming, Frost, Vampiric, Keen), `EnchantmentRegistry` | Enchantments stack in any order and any number without one class per combination. |
| 10 | Template Method | `generate/LevelGenerator.generate()` (final) + Corridor/Cave/Ring/Spoke generators, `GeneratorRegistry` | One fixed algorithm for building a level; each shape fills in only the steps that differ, and reachability is enforced once, for every shape. |
| 12 | Adapter / Facade | `factory/MonsterSource` + `legacy/LegacyBestiaryAdapter` → `legacy/LegacyBestiary`; `session/GameSession` | The adapter brings ten monsters from a CSV nobody here designed, without changing `MonsterFactory`; the facade is the one place the game is assembled and the one copy of a turn. |
| 13 | Composite / Iterator | `items/Item.children()`, `items/Chest`; `core/CompositeIterator`, `Room.contents()` | A chest is an item that holds items, so weight, value and `take` work through nesting without special cases; one iterator walks the whole tree. |
| 14 | Pipeline / Proxy | `damage/DamagePipeline` + `DamageStep`s (StateMultiplier, RangedPenalty, Defense, MinimumDamage); `items/LockedChest` | Damage is a fixed series of small steps, so defense was one new class; the locked chest has the same interface as a chest but hides its contents until a key opens it. |
| 15 | MVC (compound: Observer + Composite + Strategy) | Model: `session/GameSession`; view model: `gui/GameViewModel` (+ `MapSnapshot`, `PackNode`); view: `gui/DungeonView` + `dungeon.fxml`, `MapPainter`; controllers: `gui/GameController` (Play, Replay); looks: `gui/TileRenderer` (Tiles, Ascii, FogOfWar) | A second interface without a second game: the window observes the model, is built as a tree of nodes, and hands input to swappable controllers. The model outside `gui/` changed 2 files, 8 lines. |
