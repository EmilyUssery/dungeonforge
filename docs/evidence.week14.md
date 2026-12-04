# Week 14 Evidence — Pipeline and Proxy

**Rule of the sheet:** every number goes next to the command that produced it. A number without
its command earns half marks. Run everything from the project root after `mvn -q compile`.

Two helpers used throughout. Paste them into your shell once:

```bash
ALL()  { find src/main/java -name '*.java' -exec python3 scripts/codeonly.py {} \; ; }
WALK() { java -cp target/classes dungeonforge.Main < scripts/walkthrough14.txt 2>/dev/null; }
```

`ALL` prints every production file with comments stripped. `WALK` plays a fixed 113-command game
on the default seed: it explores every level, picks up armor and potions, tries to wear the
armor, fights its way to the boss room and tries to open the hoard.

---

## 0. The Sprint 10 carry-over (US-10.4) — on the starter, before any code

```bash
ALL | grep -c 'of(EventType.LEVEL_ENTERED'     # publishers
ALL | grep -c 'case LEVEL_ENTERED'             # consumers
ALL | grep -c 'of(EventType.DELVE_SURVIVED'    # publishers
ALL | grep -c 'case DELVE_SURVIVED'            # consumers
python3 scripts/codeonly.py src/main/java/dungeonforge/core/GameWorld.java | grep -c 'populatorFor('
WALK | grep -c 'Deep Delver'
jshell --class-path target/classes scripts/heavytake.jsh 2>/dev/null
```

**0.1** Write the six numbers and the `heavytake` line.

> On my Week 13 code (before any Week 14 change):  
> publishers LEVEL_ENTERED **0** · consumers **2** · publishers DELVE_SURVIVED **0** · consumers **2** · `populatorFor(` in GameWorld **0** · Deep Delver **0**  
> heavytake: `floor 1 -> 1   carried false`  
> (`populatorFor` and the heavy-take bug were already fixed in my Week 13 code.)

**0.2** The walkthrough reaches level 4. Why does it never print "Deep Delver"?

> Two classes listen for `LEVEL_ENTERED` (2 consumers), but no code ever published it (0 publishers). So the achievement system's Deep Delver code never even ran; even when the player went deep enough, it just didn't work.

**0.3** `populatorFor(` appears once in `GameWorld`. Is that one a call or a declaration, and what
does that tell you?

> In my code `populatorFor(` shows 0 in `GameWorld` because I had already deleted it. In the starter it appeared once as a declaration with no callers, which makes it dead code: it used to be needed, but `LevelGenerator` took over choosing populators in Week 10. Leaving an unused copy is risky, because someone could edit the wrong one or the two could drift apart.

**0.4** `heavytake` puts a 99kg anvil on the floor and types `take anvil`. Your pack holds 60kg.
Where is the anvil afterwards? Open `TakeCommand.doExecute` and name the two lines that are in
the wrong order.

> In my code the anvil stays on the floor (`floor 1 -> 1   carried false`). The two lines that have to be in order are the weight check (`player().canCarry(...)`) and `it.remove()`. In the starter, `it.remove()` ran first, so a refused anvil was already gone from the floor and never reached the pack: it just disappeared. My `TakeCommand` already checked the weight first and removed it after, so I had fixed this in Week 13.

**0.5** After US-10.4, run everything again and write the results. Which number did not move,
and why is that acceptable this sprint?

> After US-10.4: publishers LEVEL_ENTERED **1** · consumers **2** · publishers DELVE_SURVIVED **0** · consumers **2** · `populatorFor(` **0** · Deep Delver **0**  
> heavytake: `floor 1 -> 1   carried false`
>
> The `DELVE_SURVIVED` publishers stayed at 0. It kind of works now, but it still needs work: the game has no way to win yet, so there is no honest moment to publish "the player survived the dungeon." That is acceptable this sprint because it is a known carry-over for Week 15, when the game gets a real ending.

---

## 1. BEFORE the pipeline — where is damage decided? (starter or end of US-10.4)

```bash
C=src/main/java/dungeonforge/core/Combat.java
python3 scripts/codeonly.py $C | grep -c 'takeDamage('
python3 scripts/codeonly.py $C | grep -c 'damageFrom'
python3 scripts/codeonly.py $C | grep -c '0\.8'
WALK > /tmp/before-11.1.txt
grep -c 'you for' /tmp/before-11.1.txt                                        # blows landed on you
grep -o 'you for [0-9]*' /tmp/before-11.1.txt | awk '{s+=$3} END{print s}'    # total damage
grep -c 'You die in the dark' /tmp/before-11.1.txt
```

**1.1** Write the six numbers.

> takeDamage( **3** · damageFrom **3** · 0.8 **1** · blows landed on you **7** · total damage **36** · deaths **0**

**1.2** Open `Combat.monsterActs`. A melee blow and a ranged blow are computed in two different
`case` arms. List every rule about damage you can find in `Combat`, and say which arm applies it.

> **Both arms:** the state multiplier (enraged hits ×1.5, fleeing hits softer), and a minimum of 1 (`Math.max(1, ...)`). **Ranged arm only:** the ×0.8 ranged penalty, and a second minimum of 1 after the penalty. Four rules, split across two `case` arms, and the order they run in is only set by how the code happens to be nested.

**1.3** If you had to add "defense reduces damage" today, how many places in `Combat` would you
edit?

> Two places: the melee `case` arm and the ranged `case` arm, because each one calculated damage separately. If I forgot one, defense would only work against that kind of attack, for example armor would block melee hits but not ranged ones. The code doesn't force you to keep the two in sync, or even decide what order the rules run in.

---

## 2. BEFORE — the number on the status line (starter or end of US-11.1)

```bash
ALL | grep 'getDefense()' | grep -vc 'public int getDefense'    # who reads defense
ALL | grep -c 'instanceof Armor'                                # who knows what armor is
grep -c 'cannot equip' /tmp/before-11.1.txt                     # armor the walkthrough tried to wear
grep 'DEF' /tmp/before-11.1.txt | tail -1
```

**2.1** Write the three numbers and paste the status line.

> getDefense() readers **0** · instanceof Armor **0** · cannot equip **1**  
> `Delver  HP 79/80  ATK 15  DEF 3  Gold 238  XP 119  Carry 6.7/60.0kg  wielding Notched Shortsword [dmg 5] (2.5kg, 25g)`

**2.2** The status line says `DEF 3`. What has that 3 done for the player in eleven weeks?
Answer with a number from 2.1.

> Nothing. Zero lines of code read `getDefense()` (the first number in 2.1), so the 3 was loaded from `config.json`, stored and printed on the status line, but it never reduced a single hit.

**2.3** Every theme kit creates an `Armor`. What can a player do with one?

> Only carry it: pick it up, feel its weight in the pack, and count it as loot for its value. `Armor` has a `getDefense()`, but nothing called it, `instanceof Armor` appeared 0 times, and `equip` refused it (1 "cannot equip" in the walkthrough). You could not wear it.

---

## 3. BEFORE — the sword you can put down and keep swinging (starter or end of US-11.1)

```bash
printf 'equip sword\ndrop sword\nstatus\nquit\n' | java -cp target/classes dungeonforge.Main 2>/dev/null | grep -c 'wielding'
```

**3.1** Write the number. What should it be?

> **2** (lines saying `wielding` after dropping the sword)
>
> It should be **0**. Once the sword is on the floor, you are not holding it any more, so the status line should not say "wielding". It said it 2 times, so dropping did not fully work.

**3.2** Which command forgot something, and what?

> `DropCommand`. It took the sword out of the backpack (`removeItem`) but never took it out of the player's hand: it never called `unequip()`. So the player kept wielding a sword that was lying on the floor.

---

## 4. AFTER US-11.1 — the receipt for "nothing changed"

```bash
python3 scripts/codeonly.py $C | grep -c 'takeDamage('
python3 scripts/codeonly.py $C | grep -c 'damageFrom'
python3 scripts/codeonly.py $C | grep -c '0\.8'
WALK > /tmp/after-11.1.txt
diff /tmp/before-11.1.txt /tmp/after-11.1.txt | wc -l
ls src/main/java/dungeonforge/damage | wc -l
mvn -q test; grep -h 'Tests run:' target/surefire-reports/*.txt | awk -F'[:,]' '{s+=$2} END{print s}'
```

(If your `/tmp/before-11.1.txt` was taken on the *starter*, re-take it at your US-10.4 commit:
US-10.4 adds three `== Level` lines, and those are not this story's doing.)

**4.1** Write the seven numbers.

> takeDamage( **2** · damageFrom **0** · 0.8 **0** · diff lines **0** · files in damage/ **6** · tests **196**  
> (my walkthrough transcript is 457 lines with 7 blows)

**4.2** `diff` printed 0 lines over a 419-line transcript with 30 blows in it. What does that
prove, and what does it not prove?

> We changed the code, but nothing the player saw changed: the same 113 commands gave the same transcript, hit for hit, so the refactor did not break anything this game used. It does not prove every case is right: my transcript is 457 lines with only 7 blows and does not hit every combination (every monster state, ranged vs melee, every attack value). That is what the unit test `theThreeStepsReproduceWeek13ForEveryAttackStateAndKind` covers, comparing 240 cases against the old arithmetic.

**4.3** Six new files and `Combat` got one line shorter. Was that a good trade *so far*?
Be honest; §5 will change your answer.

> It depends on what we need to do next. On its own, not yet: six new files (`Hit`, `DamageStep`, `DamagePipeline` and three steps) to get exactly the same behavior as two `case` arms and a small helper is more code, not less. It only pays off if more damage rules are coming, and we knew defense was next. So at this point the pipeline is a cost paid ahead of time.

---

## 5. AFTER US-11.2 — one class and one line

Do this in order. After T3 (the step is registered) and **before** you edit any test:

```bash
mvn -q test 2>&1 | grep -c 'ERROR\]   '      # failing tests
```

Then finish the story and run:

```bash
git diff --stat <your-US-11.1-sha> -- src/main/java/dungeonforge/core/Combat.java | wc -l
python3 scripts/codeonly.py src/main/java/dungeonforge/damage/DamagePipeline.java | grep -c 'new DefenseStep()'
WALK > /tmp/after-11.2.txt
grep -c 'you for' /tmp/after-11.2.txt
grep -o 'you for [0-9]*' /tmp/after-11.2.txt | awk '{s+=$3} END{print s}'
grep -c 'You die in the dark' /tmp/after-11.2.txt
grep -c 'cannot equip' /tmp/after-11.2.txt
grep 'DEF' /tmp/after-11.2.txt | tail -1
printf 'equip sword\ndrop sword\nstatus\nquit\n' | java -cp target/classes dungeonforge.Main 2>/dev/null | grep -c 'wielding'
```

**5.1** How many tests failed the moment defense started working? Name them.

> **1** failing test: `theStandardPipelineListsItsRulesInOrder`
>
> Exactly one: `theStandardPipelineListsItsRulesInOrder`, because it lists the steps of `standard()` and a fourth step was added between the second and third. It is the only US-11.1 test that changed; every other one builds its own pipeline.

**5.2** Every monster blow in the game just got 3 points weaker and 195 of 196 tests did not
notice. Is that good news or bad news?

> Both, and it depends what you wanted the tests to guard. Good news: the US-11.1 tests build their own pipeline, so adding a rule cannot break them, and the old tests kept passing. Bad news: in all these weeks no test pinned down how much damage a monster blow actually costs the player in a real fight, so a change to every hit in the game went unnoticed.

**5.3** Write the eight numbers from the second block and paste the status line.

> Combat diff lines **0** · `new DefenseStep()` **1** · blows **7** · total damage **8** · deaths **0** · cannot equip **0** · wielding after drop **0**  
> `Delver  HP 80/80  ATK 15  DEF 6  Gold 238  XP 119  Carry 6.7/60.0kg  wielding Notched Shortsword [dmg 5] (2.5kg, 25g)  wearing Grave Shroud`

**5.4** Same 113 commands. Before: 30 blows, 247 damage, dead in the boss room. After: 33 blows,
59 damage, alive. Why are there *more* blows?

> In my game the blow count did not change: 7 before and 7 after, because my player survived both times. What changed is the damage: 36 before, 8 after. In the instructor's game there were more blows only because his player used to die partway through, so the game ended early; with defense he survived, so more monsters got a turn.

**5.5** `git diff --stat` on `Combat.java` printed nothing. Finish this sentence with numbers:
"Adding the defense rule cost ___ new class(es) and ___ changed line(s) in the pipeline, and ___
line(s) in `Combat`."

> Adding the defense rule cost **1** new class and **1** changed line in the pipeline, and **0** lines in `Combat`.

**5.6** 33 blows cost 59 points, under 2 a blow, with `DEF 12`. Which step is doing most of the
work now, and is that a pattern problem or a numbers problem?

> The minimum-damage step is doing most of the work: with `DEF 6`, most blows go below 1 and get floored back to 1, so 7 blows cost only 8 HP. That is a numbers (balance) problem, not a pattern problem: armor values are high compared to monster attack, and the pipeline makes fixing it a one-line change wherever we decide the fix belongs.

---

## 6. BEFORE the proxy — who looks inside a chest? (end of US-11.2)

```bash
find src/main/java -name '*.java' ! -name Chest.java ! -name Item.java \
  -exec python3 scripts/codeonly.py {} \; | grep -c '\.children()\|\.getContents()'
ALL | grep -c 'instanceof Chest'
jshell --class-path target/classes scripts/worldcount.jsh 2>/dev/null
```

**6.1** Write the two counts and the `worldcount` line.

> chest-content call sites **5** · instanceof Chest **3**  
> worldcount: `loot 31  monsters 27  boss-room getChests 1`

**6.2** Five call sites read a chest's contents. Name the files they are in.

> Five call sites in three files: `CompositeIterator.java` (1), `TurnSnapshot.java` (3) and `CommandParser.java` (1).

**6.3** Prediction, before you code: three places ask `instanceof Chest`. A `LockedChest` will
*not* be a `Chest`. What will each of those three places do when it meets one?

> `Room.getChests()` will skip it, so the boss room will report 0 chests. `TurnSnapshot` will not save its contents the usual way, so undo needs the locked chest's own `memento()`. `CommandParser`'s room description will treat it as an ordinary floor item and print "On the floor: Tyrant's Hoard (locked, ...)".

---

## 7. AFTER US-11.3 — the receipt, and the blind spots

```bash
for f in core/CompositeIterator commands/TakeCommand core/Room; do
  git diff --stat <your-US-11.2-sha> -- src/main/java/dungeonforge/$f.java | wc -l; done
for f in $(find src/main/java -name '*.java' ! -name LockedChest.java); do
  python3 scripts/codeonly.py $f | grep -q LockedChest && basename $f; done | sort
jshell --class-path target/classes scripts/worldcount.jsh 2>/dev/null
WALK | grep -n "Tyrant's"
find src/main/java -name '*.java' | wc -l
bash scripts/verify_wk14.sh | tail -1
```

**7.1** Write the three diff counts and the list of files.

> CompositeIterator **0** · TakeCommand **0** · Room **0**  
> Files that name LockedChest: BossRoomPopulator.java, TurnSnapshot.java, UnlockCommand.java

**7.2** `take` cannot reach inside a locked hoard and `TakeCommand.java` did not change. Explain
how, naming the one method that makes it true.

> `TakeCommand` walks the room with the composite iterator, which only goes inside an item through its `children()` method. `LockedChest.children()` returns an empty iterator while it is locked, so the walk never sees the treasure inside. The protection lives in that one method, not in `TakeCommand`.

**7.3** Paste the `worldcount` line. Loot went from 35 to ___ and monsters from 26 to ___.
Account for the loot change item by item, and say what the monster number proves.

> worldcount: `loot 30  monsters 27  boss-room getChests 0` (before: `loot 31  monsters 27  boss-room getChests 1`)
>
> Loot went from 31 to 30 and monsters stayed at 27. The 2 treasures in the hoard are now hidden behind the lock (−2), and the new key on the floor counts as 1 item (+1), so 31 − 2 + 1 = 30. Monsters unchanged proves the key was placed without a dice roll, so the rest of the dungeon was generated exactly the same.

**7.4** `boss-room getChests` went from 1 to 0, and the hoard is still on the floor. Was your
6.3 prediction right? Is this a bug today?

> Yes: `getChests` asks `instanceof Chest` and a `LockedChest` is not one, so the boss room reports 0. It is not a bug today, because only `look` uses `getChests` and `look` lists other containers through `children()`. But it is a trap for anyone who later uses `getChests` to mean "every container".

**7.5** Paste the `WALK | grep` output. Which line shows protection and which shows the proxy
getting out of the way?

> `WALK | grep -n "Tyrant's"` printed nothing: my dungeon is laid out differently from the reference map, so the fixed walkthrough never reaches the boss room.
>
> In a game that reaches the boss room, the line `On the floor: Tyrant's Hoard (locked, 11.5kg)` shows the protection, and `The Tyrant's Key turns. Tyrant's Hoard opens.` followed by the item list shows the proxy getting out of the way. My test `lookListsTheContentsOnlyOnceTheChestIsOpen` proves both.

**7.6** The "locked" line says `11.5kg`. An empty chest weighs 5.0kg. What did the proxy just tell a
player who has not found the key, and is that a defect?

> It tells the player there is about 6.5kg of something inside, so the chest is worth opening. That is not a defect: `getWeight()` is deliberately not guarded, because you can feel how heavy a real chest is without opening it.

**7.7** File count and harness line.

> **108** Java files · `verify_wk14.sh`: **48 / 49** (the one miss is "the walkthrough opens the hoard", for the reason in 7.5)

---

## 8. The honest accounting

**8.1 Pipeline.** One thing it bought, with a number from §5. One thing it cost, with a number
from §4.

> Bought: adding defense cost 1 new class, 1 line in the pipeline and 0 lines in `Combat` (§5). Cost: 6 new files for exactly the same behavior at first (§4, diff = 0).

**8.2 Proxy.** One thing it bought, with a number from §7. One thing it cost, with a number
from §7.

> Bought: `CompositeIterator`, `TakeCommand` and `Room` changed 0 lines, yet nothing can reach inside a locked chest (§7.1). Cost: 3 other files still had to learn the proxy exists (`BossRoomPopulator`, `TurnSnapshot`, `UnlockCommand`), and `getChests` silently stopped counting the hoard (§7.4).

**8.3** Hours per story, actual:

| Story | Points | Hours |
|---|---|---|
| US-10.4 | 1 | about 1.5 hours in total for all four stories, done together in one session (estimate) |
| US-11.1 | 3 | (included above) |
| US-11.2 | 3 | (included above) |
| US-11.3 | 3 | (included above) |

**8.4 Retro line.** One sentence: what will you do differently in Sprint 12?

> Make sure I don't mess up the code: unzip the starter over my project instead of into a separate folder, run `mvn test` before every commit, and keep a file closed in the editor while a tool is changing it.
