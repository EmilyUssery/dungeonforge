# Week 15 Evidence — MVC: Tidy the Debt, Then Put a Window on It

**Rule of the sheet:** every number goes next to the command that produced it. A number without
its command earns half marks. Run everything from the project root after `mvn -q compile`.
Each section says which tree to run it on. If you have already moved past that tree,
`git stash`, check out the commit, measure, and come back.

```bash
J() { jshell --class-path target/classes "scripts/$1" 2>/dev/null; }      # run one .jsh script
WALK() { java -cp target/classes dungeonforge.Main < scripts/walkthrough15.txt 2>/dev/null; }
```

---

## 0. Part 0 — does JavaFX work on your machine? (starter)

```bash
mvn javafx:run
```

**0.1** Copy the second line of the window.

> The second line reads `JavaFX 21.0.5 on Java` followed by my JDK version (the starter's check window builds it from `javafx.runtime.version` and `java.version`). The window opened, so Part 0 worked.

**0.2** JavaFX is not part of the JDK. Which two lines of `pom.xml` bring it in, and why does the
same `pom.xml` work on Windows, macOS and Linux?

> The two `<dependency>` blocks with `groupId` `org.openjfx`: `javafx-controls` and `javafx-fxml` (version `${javafx.version}` = 21.0.5). The same `pom.xml` works everywhere because Maven looks at which computer it is running on and downloads the JavaFX files built for that system (Windows, Mac or Linux).

---

## 1. BEFORE US-12.1 — the compass (starter)

```bash
J compass.jsh
grep -n '"ease"' src/main/java/dungeonforge/generate/LevelGenerator.java
```

**1.1** Write the four numbers and the line number.

```
doors 3046   wrong-way-back 380   levels 200   undrawable 149
91:            case "ease" -> "west";
```
doors 3046, wrong-way-back 380, levels 200, undrawable 149. The typo is on **line 91**.

**1.2** 380 doors lead back the wrong way. Using the line you found, say which direction they
lead back, and what a player feels.

> Because the case says `"ease"`, `opposite("east")` never matches and falls through to the default, so the door leads back **south** instead of west. Going back the way you came puts you somewhere else. As a player it felt like moving didn't work and it was hard to get where I wanted; after the fix, moving was much faster and I could actually get through the levels.

**1.3** Week 10 has a test called `everyDoorLeadsBothWays`. It passes on this tree. Read it and say
in one sentence why it cannot catch this bug.

> It only checked that every door leads back *somewhere*, not that it leads back *the right way*, so a west door going south still passed.

**1.4** 149 of 200 levels are "undrawable": no flat grid puts every room on its own square with
every door one step in its direction. Which shape is undrawable even with the typo fixed, and why?

> The old **Ring**. It joined every room with a `north` door, so if you only ever go north you keep going up and never come back to where you started. A loop needs north, east, south and west, so it cannot be drawn on a flat grid.

---

## 2. BEFORE US-12.2 — the small debts (end of US-12.1)

```bash
J compass.jsh
printf 'look\nstatus\nquit\n' | java -cp target/classes dungeonforge.Main 2>/dev/null | grep -c '] >'
J dice.jsh
J meter.jsh
```

**2.1** Write the compass line, then the three results.

```
doors 3010   wrong-way-back 0   levels 200   undrawable 0
3
crypt_warden attack 9
hoarfrost_elk attack 5
warnings 1
```
Compass fixed (0 wrong-way, 0 undrawable). Prompts: **3** (my own Week 12 `Main` already printed the prompt, so I did not have the 0 the starter shows). Dice: warden **9**, elk **5**. Warnings: **1**.

**2.2** Three commands went in and the console showed `0` prompts. `Main` calls `session.prompt()`
on every pass. Where does the prompt go?

> Nowhere. In the starter, `Main` calls `session.prompt()` but never prints what it returns, so the text is made and thrown away. (My code already did `System.out.print(session.prompt())`, which is why I counted 3.)

**2.3** `crypt_warden` is `2d6+3`. What is the true average, and where did the missing point go?

> One d6 averages 3.5, so 2d6 averages 7, plus 3 = **10**. The old code rounded each die down on its own (3.5 → 3, twice), losing half a point two times = one point. Rounding once at the end keeps it at 10.

**2.4** Week 12's test asserts that the warden's attack is 9. After US-12.2 it asserts 10. Was the
old test wrong, or was it right about a different program?

> It was right about a different program. The test checked what the code did back then (9). The code was fixed, so the test had to change to 10 to match the corrected rule.

**2.5** After US-12.2, run the three commands again.

```
doors 3010   wrong-way-back 0   levels 200   undrawable 0
3
crypt_warden attack 10
hoarfrost_elk attack 6
warnings 2
```
Warden **10**, elk **6**, warnings **2** (it warns, stays quiet while low, re-arms after recovering, warns again).

---

## 3. BEFORE US-12.3 — can the game be won? (end of US-12.2)

```bash
ALL() { find src/main/java -name '*.java' -exec python3 scripts/codeonly.py {} \; ; }
ALL | grep -c 'EventType.DELVE_SURVIVED'
WALK | grep -c 'VICTORY'
WALK | tail -6
```

**3.1** Write the two numbers and paste the tail.

```
0      <- publishers of EventType.DELVE_SURVIVED
0      <- VICTORY lines in the walkthrough
[Exploring | HP 39/80] >
  You lay down your pack.
  === YOU leave the dungeon behind === 'quests' for your record, or 'quit'.

  Delver  HP 39/80  ATK 15  DEF 9  Gold 894  XP 447  Carry 19.6/60.0kg  ...
  Actions this session: 107   |   undo stack depth: 25
```
Nothing ever published "you won", so the walkthrough reached the hoard and just left.

**3.2** After US-12.3, the same three commands.

```
1      <- publishers of EventType.DELVE_SURVIVED (GameContext.claimVictory)
1      <- VICTORY lines in the walkthrough
[Game Over | HP 39/80] >
  You lay down your pack.

  Delver  HP 39/80  ATK 15  DEF 9  Gold 1114  XP 447  Carry 19.6/60.0kg  ...
  Actions this session: 107   |   undo stack depth: 25
```
The hoard paid out (gold 894 → 1114) and the game ends in Game Over after VICTORY.

**3.3** `AchievementSystem` and `CombatLog` both handle `DELVE_SURVIVED`, and neither changed in
US-12.3. What does that tell you about the Observer pattern you built in Week 5?

> Listeners don't need to know who sends an event. `AchievementSystem` and `CombatLog` had been subscribed since Week 5; once something finally published `DELVE_SURVIVED`, they just worked with no changes. Adding a publisher did not touch any listener.

---

## 4. Observer — US-12.4 (measure 4.1 on the end of US-12.3, before any code)

```bash
J transcript.jsh
WALK | md5sum
```

**4.1** Write both.

```
transcript lines 338   repeated-in-a-row 1
a228f316a86cdaa914ada4ec02216cc7  -
```

**4.2** 51 lines repeat the line before them. Open `GameSession.TranscriptRecorder` and name the
missing line. Which events trigger it?

> The missing line is `formatter.clear();` after each event in `TranscriptRecorder.onEvent`. Without it, an event that prints nothing (like `XP_GAINED`, `GOLD_GAINED`, `ROOM_CLEARED` with no text) leaves the previous line in the formatter, so it is recorded again. In my project this line was already there from Week 12, which is why my count is 1 and not 51.

**4.3** After US-12.4, the same two commands.

```
transcript lines 338   repeated-in-a-row 1
a228f316a86cdaa914ada4ec02216cc7  -
```
Same as 4.1: `TURN_ENDED` prints nothing, so the transcript and the console are byte-identical (same md5).

**4.4** One repeat is left. Find it and say whether it is a bug.

> Line 197: `Frost Wight is now hunting.` twice in a row. There were two Frost Wights in the room and each started hunting, so each prints its own line. That is correct, not a bug.

**4.5** The transcript lost 50 lines and the console printed the same bytes. Why did the console
never have the bug?

> The console printer has its own code, and that code already cleared its formatter after every event. Only the recorder forgot. Two views meant two copies of the printing logic, and they didn't match.

**4.6** `GameViewModel` refreshes on `TURN_ENDED` and on nothing else, even though a fight
publishes a dozen events. Give the reason in terms of what a refresh in the middle of a turn
would show.

> In the middle of a turn things are half done: the player has hit but the monster hasn't answered, or a monster is dead but the room hasn't been cleared. A refresh then could show the wrong HP or a monster that is already gone. Waiting for `TURN_ENDED` shows the finished turn, and it is one refresh instead of a dozen.

---

## 5. Composite — the window (end of US-12.5)

```bash
G=src/main/java/dungeonforge/gui
for f in DungeonView MapPainter; do
  python3 scripts/codeonly.py $G/$f.java | grep -c 'GameSession\|runLine\|getPlayer\|getContext\|dungeonforge.core'; done
find src/main/java -name '*.java' ! -path '*/gui/*' -exec python3 scripts/codeonly.py {} \; | grep -c 'import javafx'
mvn javafx:run
```

**5.1** Write the three numbers.

```
0    <- DungeonView
0    <- MapPainter
0    <- javafx imports outside gui/
```

**5.2** Play `walkthrough15.txt` in the window: arrows/WASD and Space where you can, a click on a
gold square at least once, typing only where you must. Count each.

> I mostly typed commands in the box and pressed Enter, used Space to attack, and clicked squares and action buttons. Arrow keys: about 0 — they did nothing at first because the text box had focus when the window opened. We fixed that (commit "start with the map focused"), so now the map has focus at start and the arrows work right away.

**5.3** Two classes could be called "the controller" this week. Name both, and say which one MVC
means.

> `DungeonView` (JavaFX calls it the controller because of `fx:controller`) and `PlayController` / `ReplayController`. MVC means **PlayController / ReplayController**: they turn keys and clicks into game commands. `DungeonView` is really the **View**, because it shows things.

**5.4** The pack panel is a `TreeView`, and `PackNode` builds it with one recursive method that
never asks what kind of item it is holding. Which Week 13 method makes that possible, and what does
a locked chest show?

> Week 13's `Item.children()` (Composite). Every item lists what is inside it the same way, so `PackNode` never checks the type. A locked chest (Week 14's Proxy) answers with no children until it is unlocked, so the tree shows it as a closed leaf.

---

## 6. Strategy — controller and look (end of US-12.6)

```bash
diff <(git show <your-US-12.5-sha>:src/main/java/dungeonforge/gui/MapPainter.java | sed -n '/void drawTile/,/^    }/p') \
     <(sed -n '/void drawTile/,/^    }/p' src/main/java/dungeonforge/gui/TilesRenderer.java)
python3 scripts/codeonly.py src/main/java/dungeonforge/gui/DungeonView.java | grep -c 'PlayController\|ReplayController'
mvn javafx:run -Djavafx.args="--replay=scripts/walkthrough15.txt"
```

**6.1** How many lines does the `diff` print, and what is the one difference?

> In my project the square drawing was written straight into `TilesRenderer.drawTile` (US-12.5 and US-12.6 went in together in one commit), so there is no separate US-12.5 `MapPainter.drawTile` to diff against. `MapPainter` now has no `drawTile` and no `fillText`; it only calls `renderer.drawTile(` once per square.

**6.2** Write the grep count.

```
0
```

**6.3** In the window: press Space sixty times. Which level and which mode are you in? Switch to
`play` and press an arrow. What happens, and which pattern decided it?

> After 60 presses of Space I am on **Level 3 (Frost)**, in **Combat** mode, room L3R7. Switching to `play` and pressing an arrow does not move me: the game says I cannot do that in Combat. The new controller (Strategy) only sends the word "north"; the **State** pattern (CombatState) decides that walking is not allowed.

**6.4** `FogOfWarRenderer` holds another `TileRenderer` and adds a rule in front of it. Which
earlier pattern is that shape, and what is it doing differently from the Week 9 one?

> **Decorator.** `FogOfWarRenderer` wraps another `TileRenderer` and adds a rule in front of it, just like Week 9's weapon decorators wrapped a weapon. The difference: Week 9 **added** something (extra damage); the fog **takes away** — it hides squares and only lets the inner renderer draw what you have seen.

---

## 7. The receipt — what did a whole GUI cost the model? (end of US-12.6)

```bash
git diff --stat <your-US-12.3-sha> -- src/main/java ':!src/main/java/dungeonforge/gui'
ls src/main/java/dungeonforge/gui | wc -l
bash scripts/verify_wk15.sh | tail -1
```

**7.1** Paste the `--stat` output and the two other results.

```
 src/main/java/dungeonforge/events/EventType.java    | 4 +++-
 src/main/java/dungeonforge/session/GameSession.java | 4 ++++
 2 files changed, 7 insertions(+), 1 deletion(-)
15
55 / 55
```

**7.2** Of those 12 lines, how many are comments, and what do the rest do?

> Mine is 8 lines, not 12, because the recorder's `formatter.clear();` was already in my code from Week 12. **3** are comments. The other 5: `MESSAGE` → `MESSAGE,` (two lines in the diff), the new `TURN_ENDED` constant, the `import EventType;`, and the one line in `runLine` that publishes `TURN_ENDED`.

---

## 8. The honest accounting

**8.1** One thing MVC bought, with a number from §7. One thing it cost, with a number from §5
or §4.

> **Bought:** a whole new window cost only **2 files / 8 lines** in the game itself (§7). **Cost:** the window is **15 files** in `gui/`, while the console is one small class, and the window keeps a second copy of the state that only refreshes at the end of a turn (§4.6). It is more code to understand.

**8.2** Hours per story, actual:

| Story | Points | Hours |
|---|---|---|
| US-12.1 | 3 | 1.5 |
| US-12.2 | 2 | 0.5 |
| US-12.3 | 2 | 0.5 |
| US-12.4 | 3 | 0.5 |
| US-12.5 | 3 | 1 |
| US-12.6 | 3 | 0.5 |

**8.3 Retro line.** One sentence: what would you tell yourself on day one of this course?

> Keep watching Trevor's videos, try to figure it out, and just keep going. Honestly I think I learn better in a classroom than on my own, so ask for help sooner.
