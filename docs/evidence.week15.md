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

> ✍️ _your answer_

**0.2** JavaFX is not part of the JDK. Which two lines of `pom.xml` bring it in, and why does the
same `pom.xml` work on Windows, macOS and Linux?

> ✍️ _your answer_

---

## 1. BEFORE US-12.1 — the compass (starter)

```bash
J compass.jsh
grep -n '"ease"' src/main/java/dungeonforge/generate/LevelGenerator.java
```

**1.1** Write the four numbers and the line number.

> ✍️ _your answer_

**1.2** 380 doors lead back the wrong way. Using the line you found, say which direction they
lead back, and what a player feels.

> ✍️ _your answer_

**1.3** Week 10 has a test called `everyDoorLeadsBothWays`. It passes on this tree. Read it and say
in one sentence why it cannot catch this bug.

> ✍️ _your answer_

**1.4** 149 of 200 levels are "undrawable": no flat grid puts every room on its own square with
every door one step in its direction. Which shape is undrawable even with the typo fixed, and why?

> ✍️ _your answer_

---

## 2. BEFORE US-12.2 — the small debts (end of US-12.1)

```bash
J compass.jsh
printf 'look\nstatus\nquit\n' | java -cp target/classes dungeonforge.Main 2>/dev/null | grep -c '] >'
J dice.jsh
J meter.jsh
```

**2.1** Write the compass line, then the three results.

> ✍️ _your answer_

**2.2** Three commands went in and the console showed `0` prompts. `Main` calls `session.prompt()`
on every pass. Where does the prompt go?

> ✍️ _your answer_

**2.3** `crypt_warden` is `2d6+3`. What is the true average, and where did the missing point go?

> ✍️ _your answer_

**2.4** Week 12's test asserts that the warden's attack is 9. After US-12.2 it asserts 10. Was the
old test wrong, or was it right about a different program?

> ✍️ _your answer_

**2.5** After US-12.2, run the three commands again.

> ✍️ _your answer_

---

## 3. BEFORE US-12.3 — can the game be won? (end of US-12.2)

```bash
ALL() { find src/main/java -name '*.java' -exec python3 scripts/codeonly.py {} \; ; }
ALL | grep -c 'EventType.DELVE_SURVIVED'
WALK | grep -c 'VICTORY'
WALK | tail -6
```

**3.1** Write the two numbers and paste the tail.

> ✍️ _your answer_

**3.2** After US-12.3, the same three commands.

> ✍️ _your answer_

**3.3** `AchievementSystem` and `CombatLog` both handle `DELVE_SURVIVED`, and neither changed in
US-12.3. What does that tell you about the Observer pattern you built in Week 5?

> ✍️ _your answer_

---

## 4. Observer — US-12.4 (measure 4.1 on the end of US-12.3, before any code)

```bash
J transcript.jsh
WALK | md5sum
```

**4.1** Write both.

> ✍️ _your answer_

**4.2** 51 lines repeat the line before them. Open `GameSession.TranscriptRecorder` and name the
missing line. Which events trigger it?

> ✍️ _your answer_

**4.3** After US-12.4, the same two commands.

> ✍️ _your answer_

**4.4** One repeat is left. Find it and say whether it is a bug.

> ✍️ _your answer_

**4.5** The transcript lost 50 lines and the console printed the same bytes. Why did the console
never have the bug?

> ✍️ _your answer_

**4.6** `GameViewModel` refreshes on `TURN_ENDED` and on nothing else, even though a fight
publishes a dozen events. Give the reason in terms of what a refresh in the middle of a turn
would show.

> ✍️ _your answer_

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

> ✍️ _your answer_

**5.2** Play `walkthrough15.txt` in the window: arrows/WASD and Space where you can, a click on a
gold square at least once, typing only where you must. Count each.

> ✍️ _your answer_

**5.3** Two classes could be called "the controller" this week. Name both, and say which one MVC
means.

> ✍️ _your answer_

**5.4** The pack panel is a `TreeView`, and `PackNode` builds it with one recursive method that
never asks what kind of item it is holding. Which Week 13 method makes that possible, and what does
a locked chest show?

> ✍️ _your answer_

---

## 6. Strategy — controller and look (end of US-12.6)

```bash
diff <(git show <your-US-12.5-sha>:src/main/java/dungeonforge/gui/MapPainter.java | sed -n '/void drawTile/,/^    }/p') \
     <(sed -n '/void drawTile/,/^    }/p' src/main/java/dungeonforge/gui/TilesRenderer.java)
python3 scripts/codeonly.py src/main/java/dungeonforge/gui/DungeonView.java | grep -c 'PlayController\|ReplayController'
mvn javafx:run -Djavafx.args="--replay=scripts/walkthrough15.txt"
```

**6.1** How many lines does the `diff` print, and what is the one difference?

> ✍️ _your answer_

**6.2** Write the grep count.

> ✍️ _your answer_

**6.3** In the window: press Space sixty times. Which level and which mode are you in? Switch to
`play` and press an arrow. What happens, and which pattern decided it?

> ✍️ _your answer_

**6.4** `FogOfWarRenderer` holds another `TileRenderer` and adds a rule in front of it. Which
earlier pattern is that shape, and what is it doing differently from the Week 9 one?

> ✍️ _your answer_

---

## 7. The receipt — what did a whole GUI cost the model? (end of US-12.6)

```bash
git diff --stat <your-US-12.3-sha> -- src/main/java ':!src/main/java/dungeonforge/gui'
ls src/main/java/dungeonforge/gui | wc -l
bash scripts/verify_wk15.sh | tail -1
```

**7.1** Paste the `--stat` output and the two other results.

> ✍️ _your answer_

**7.2** Of those 12 lines, how many are comments, and what do the rest do?

> ✍️ _your answer_

---

## 8. The honest accounting

**8.1** One thing MVC bought, with a number from §7. One thing it cost, with a number from §5
or §4.

> ✍️ _your answer_

**8.2** Hours per story, actual:

| Story | Points | Hours |
|---|---|---|
| US-12.1 | 3 | |
| US-12.2 | 2 | |
| US-12.3 | 2 | |
| US-12.4 | 3 | |
| US-12.5 | 3 | |
| US-12.6 | 3 | |

**8.3 Retro line.** One sentence: what would you tell yourself on day one of this course?

> ✍️ _your answer_
