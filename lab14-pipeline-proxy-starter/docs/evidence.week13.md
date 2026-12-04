# Week 13 Evidence — ANSWER KEY

Fill this in as you go. Parts 0–3 and Part 5 are graded on the **measurement**, not the prose.

**Every counting command pipes through `scripts/codeonly.py`.** The reference solution's own
javadoc contains the strings `getChest()` and `private Chest chest`. Grep the code, not the
commentary.

> Answers in **ANSWER** blocks. Every number was produced by running the command against the
> shipped trees.

---

## 0. The Sprint 9 carry-over (US-9.4)

Open `events/DamageMeter.java` and find where its warning level comes from.

**Paste that line.**

```java
this.threshold = (int) Math.round(threshold * GameConfig.getInstance().getDouble("playerStartingHp"));
```

**`playerStartingHp` is a constant in `config.json`. In one sentence: what is the meter supposed
to be asking, and who is it asking instead?**

> **ANSWER** — it should be asking **this player** for their current maximum
> (`player.getMaxHp()`); it is asking **config** for the value every player starts with.

**Now try to write a test that proves it is wrong.**

**What stops you?** **There is no `setMaxHp`.**

> **ANSWER** — nothing in the game can change a maximum, so `playerStartingHp` and
> `player.getMaxHp()` are always equal and no test can tell the right answer from the wrong one.

**One sentence: why did this defect survive four sprints?**

> **ANSWER** — because it was **unobservable**. Full marks for any answer naming
> unobservability; "nobody looked" earns little, because people did look — I wrote it up in two
> previous divergence reports and still could not test it.

---

## 1. BEFORE — count the files

```bash
for f in $(find src/main/java -name '*.java'); do
  python3 scripts/codeonly.py "$f" | grep -qE 'getChest\(\)|hasChest\(\)|setChest\(' && echo "$f"
done
```

**List them:**

```
src/main/java/dungeonforge/commands/TakeCommand.java
src/main/java/dungeonforge/commands/TurnSnapshot.java
src/main/java/dungeonforge/commands/CommandParser.java
src/main/java/dungeonforge/factory/RoomPopulator.java
src/main/java/dungeonforge/core/GameWorld.java
src/main/java/dungeonforge/core/Room.java
```

**How many?** **6**

**Now the sentence. Name the count and say what it is a count OF.** *(Two points. "Six files use
getChest" is not it — six files know *something*, and naming that thing is the answer.)*

> **ANSWER** — **Six files know that a room keeps items in exactly two places.**
>
> **Zero marks** for "six files use `getChest()`" — that restates the grep. Also accept: *"six
> files would have to change to add a third kind of container."*

**And one more count:**

```bash
grep -rln "carriedWeight\|totalWeight" src/main/java/
```

**Result:** **nothing — no output at all**

> **ANSWER** — the command prints **nothing**. Not a number, not a file: the grep matches
> nowhere in the starter.
>
> ⚠️ **"60kg" is the wrong answer and it is the wrong *kind* of answer.** 60kg is what the status
> line *displays*; this command asks what code *sums the weights*, and the answer is that none
> does. Expect this confusion from more than one student — it is the whole point of the question,
> and getting it wrong means they read the status line instead of running the command.
>
> *(For contrast: run the same grep on the finished build and it returns `core/Player.java` and
> `commands/TakeCommand.java`. Zero files → two files is the Part 3 row.)*

**Every `Item` has declared `getWeight()` since Week 1. In one sentence, what does that result
mean about the number on your status line?**

> **ANSWER** — `Carry 60.0kg` is the **capacity**, read from config and compared with nothing.
> Every item's weight has been declared for ten weeks and never added up. Same family as
> `DamageMeter` in Week 12: a number that was always there and never meant anything.

---

## 2. BEFORE — the two halves

Open `commands/TakeCommand.java`. Put `takeFromFloor()` and `takeFromChest()` side by side.

**Paste both:**

```java
    private Item takeFromFloor() {
        for (Item i : room().getFloorItems()) {
            if (matches(i)) { room().getFloorItems().remove(i); return i; }
        }
        return null;
    }

    private Item takeFromChest() {
        if (!room().hasChest()) return null;
        for (Item i : room().getChest().getContents()) {
            if (matches(i)) { room().getChest().getContents().remove(i); return i; }
        }
        return null;
    }
```

**Ignoring the collection each one walks, how many lines actually differ?** **2**

> **ANSWER** — and the honest answer is **two differences, not a line count**:
>
> 1. the collection expression — `room().getFloorItems()` versus `room().getChest().getContents()`
> 2. one **extra guard line**, `if (!room().hasChest()) return null;`, which exists only because
>    the second container can be absent
>
> The loop body is otherwise identical. Full marks for naming both; part marks for the collection
> alone. If a student answers "7" they ran `diff | grep -c` and should be asked what it counted.

**Now play the game.** `mvn -q exec:java`, then: go north, kill whatever is there, `look`,
`take <the chest's name>`.

**Paste those four lines of output:**

```
  You hit Barrow Wight for 10.
  Barrow Wight dies. +14 XP.

  [L1R1] Level 1: Crypt
  Iron-bound Chest:
    - Vial of Still Water [heals 21] (0.4kg, 25g)
    - Vampiric Bone Shortsword [dmg 6] [drain 1] (2.0kg, 140g)
    - Grave Shroud [def 3] (3.0kg, 43g)
  Exits: south, north

take Iron-bound
  There is nothing like that here.
```

**The game listed a chest, let you take something out of it, and then said it does not exist.
Which of those three statements is false?**

> **ANSWER — none of them.** This is the highest-value conceptual answer in Part 0 and the common
> wrong answer is *"the third one — the chest obviously exists, `look` just showed it."*
>
> Every one of the three is correct:
>
> - `look` correctly reports a chest. There is one.
> - `take vial` correctly reaches into it. The contents are `Item`s.
> - `take Iron-bound` correctly reports that **there is no `Item` by that name here** — because a
>   `Chest` is not an `Item`. `TakeCommand` searches items, and the chest is not one.
>
> **The game is consistent. The model is wrong.** A student who picks one line and calls it a bug
> is looking for a defect in the code; the defect is in the type hierarchy, and that is why this
> week is about a pattern rather than a fix.
>
> Give **part marks** for "the chest doesn't exist is false" — they have spotted the absurdity,
> which is most of the way there — and press them in lab on *which line is lying*. The answer
> that none of them is lying is what makes the rest of the week make sense.

**Open `items/Chest.java` and read the comment at the top. When was it written?** **Week 4**

---

## 3. BEFORE — the counting

```bash
C="python3 scripts/codeonly.py"
$C src/main/java/dungeonforge/core/Room.java | grep -cE 'List<Item> floorItems|private Chest chest'
$C src/main/java/dungeonforge/commands/TakeCommand.java | grep -cE 'private Item takeFrom'
$C src/main/java/dungeonforge/items/Chest.java | grep -c 'implements Item'
```

| | Before | After |
|---|---|---|
| files that know a room has two containers | **6** | **0** |
| collections a `Room` keeps items in | **2** | **1** |
| search methods in `TakeCommand` | **2** | **0** (one inline loop) |
| `Chest` is an `Item` (yes/no) | **no** | **yes** |
| files that sum item weight | **0** | **2** (`Player`, `TakeCommand`) |
| `take <chest>` works (yes/no) | **no** | **yes** |
| `totalLoot()` after dropping two items | **unchanged** | **+2** |

*(After column at the end of the sprint. **Nothing in it may be a guess.**)*

> **ANSWER** — the Before column above matches what a correct student submits, and all six values
> in their partially-filled sheet were right. The After column is measured on the finished build.
>
> One note on the "files that sum item weight" row: the grep returns `Player.java` **and**
> `TakeCommand.java`, because `canCarry()` is called from the take path. A student who answers
> "1" has only looked where the method is defined, not where it is used. Accept 1 or 2 with the
> command shown.

---

## 4. The gap US-10.2 leaves on purpose

Finish US-10.2, then play the game again and try `take <the chest's name>`.

**What happened?** **Nothing changed — `There is nothing like that here.` again.**

**Complete this sentence:**

> A chest is an `Item` now and I still cannot pick one up, because **the room's contents are a
> tree now and the walk is still flat — `RoomContentsIterator` was built for two lists, so it
> offers the chest's *contents* and never the chest itself.**

> **ANSWER** — full marks requires naming the mismatch between the **data's shape** and the
> **traversal's shape**. "Because the iterator wasn't updated" is half an answer; the point is
> *why* it needed updating.
>
> Worth adding in lab: the roll-up already works at this stage — `chest.getWeight()` returns
> 10.4 — but `look` still prints the bare name, because `describeRoom()` is not rewritten until
> US-10.3. So the composite is correct and **invisible**, which is a third face of the same gap.

**Which story owns that, and which of its acceptance criteria?** **US-10.3 — AC4 (and AC7).**

> **ANSWER** — AC4 (the composite walk, and `remove()` not throwing) is where the capability
> arrives; AC7 is the behavioural half that says `take <chest>` works. Accept either or both.

---

## 5. AFTER — the receipt

### The deletion

```bash
ls src/main/java/dungeonforge/core/RoomContentsIterator.java
grep -rl 'RoomContentsIterator' src/
mvn test
```

**Paste all three.**

```
ls: cannot access 'src/main/java/dungeonforge/core/RoomContentsIterator.java': No such file or directory

(no output)

[INFO] Tests run: 183, Failures: 0, Errors: 0, Skipped: 0
```

> **ANSWER** — **183** if they wrote the seven US-10.1 tests the sprint asks for. The shipped
> reference reports **182**, because its test file was written in final form and never had the
> empty-collection test. Either number is correct for the student's own build; what matters is
> that it is green with the file gone.

**US-10.1's tests were written against a class that no longer exists, and they still pass. In one
sentence: what were they actually asserting?**

> **ANSWER — and the question's premise is wrong, which is worth bonus marks to catch.**
>
> **Three of the seven still pass unchanged. Four had to move.** Measured:
>
> | US-10.1 test | After US-10.3 |
> |---|---|
> | `removeBeforeNextIsAnErrorRatherThanAGuess` | **unchanged** |
> | `takeCommandHasExactlyOneSearchPath` | **unchanged** |
> | `countingLootNoLongerForgetsTheFloor` | **unchanged** |
> | `oneWalkReachesItemsWhereverTheRoomKeepsThem` | 3 items becomes **4** |
> | `theWalkIsHonestWhenOneCollectionIsEmpty` | 1 becomes **2** |
> | `removeTakesTheItemOutOfWhicheverCollectionItWasIn` | two assertions move |
> | `twoOfTheSixFilesNoLongerKnowARoomHasTwoContainers` | **inverts** |
>
> The three that survived assert the **iterator's contract**. The four that moved assert **how
> many things are in a room** — and the composite legitimately changed that answer, because a
> chest is now one of the things, which is exactly what `take <chest>` depends on.
>
> **The sentence:** *they were asserting the contract of `Room.contents()`, not the structure
> behind it — and the ones that had to change were the ones asserting structure.*
>
> **Bonus** for any student who says "actually, some of them did change." They measured.

### The bug nobody reported

**Read the version of `totalLoot()` you started the week with. What did it count?**
**Chest contents only.**

**What did it NOT count?** **Loose items on the floor — the branch was never written.**

**Why was that invisible?** **Generation puts zero loose items on a floor; everything starts
inside a chest, so the missing branch was never executed until a player dropped something.**

**Paste your before-and-after measurement** — `totalLoot()` with nothing on the floor, then after
dropping two items.

```
                              starter   finished
totalLoot() at generation        25         25
after dropping 2 on the floor    25         27
```

**One sentence, and be careful with it: did Iterator FIND this bug?** *(There is a wrong answer
that sounds good.)*

> **ANSWER — no.** Writing the walk **once** meant the floor branch could not be forgotten.
> Duplication let one of two branches rot and nothing exercised it.
>
> **Zero marks** for "yes, the pattern found a bug." Third time this distinction has been asked —
> Week 9's honest half and Week 10's were the first two.
>
> **Also accept, and it is a better answer:** *"the rewrite found it, because rewriting forced
> somebody to read the old version."* That student has noticed the mechanism is attention, not
> the pattern.

---

## 6. AFTER — what an iterator cannot do

**After US-10.1, how many files still knew a room had two containers?** **4**

**Name them, and for each one say why `Room.contents()` could not serve it:**

| File | Why not |
|---|---|
| `CommandParser.describeRoom()` | prints "On the floor: X" and "Iron-bound Chest: Y" — different sentences to a player, and a walk that forgets structure cannot tell them apart |
| `TurnSnapshot` | has to put things **back**, and a flat walk records what was in the room, not which collection each thing returns to |
| `RoomPopulator` | has to put a chest **somewhere**, and "somewhere" was a field of its own |
| `Room` itself | is allowed to know how it stores things. That is its job. |

> **ANSWER** — accept any three of the four. `Room` is the one students forget to count, and it is
> the one that is not a problem. A student who answers "3" and omits `Room` on purpose, saying so,
> earns full marks.

**One of those three still reads the room's collections directly in your finished code. Which,
and is that a failure to finish the refactor? Answer yes or no and defend it.**

> **ANSWER** — **`CommandParser.describeRoom()`**, and **no.** It genuinely needs location; an
> iterator that forgets structure is the wrong tool for a caller whose entire job is reporting
> structure. US-10.1's javadoc names this method specifically, so a student who cites that has
> read the code they were given.

**For the other two: what fixed them — a better iterator, or something else?**

> **ANSWER** — **not a better iterator.** Composite fixed them, by **removing the second
> collection** so there was no longer a "where" to lose. Full marks requires naming that it was
> the data structure, not the traversal.

---

## 7. AFTER — the honest accounting

### Composite's trade

**Head First puts `add()` on the Component and lets leaves throw (p. 364). You did not.**

**Name one thing a caller cannot write.** **`item.add(thing)` against an `Item`** — it needs a
cast or an `instanceof` to know it holds a `Chest`.

**Name one thing that cannot go wrong at run time.** **`potion.add(x)` cannot be called at all,
so it cannot throw.** The error moved to compile time.

**Which would you choose for a library used by strangers? Is that the same answer you gave for
this codebase?**

> **ANSWER** — either choice earns full marks **with a reason**, and the marks are for noticing
> the answer *can* differ.
>
> Strong version: *"Transparency for a library, because strangers are buying a uniform interface
> and `UnsupportedOperationException` is an idiom they already know from `Arrays.asList`. Safety
> here, because one team owns every caller and a compile error costs less than a run-time one."*
>
> **Zero** for a preference with no reason. **Half** for a reason that does not distinguish the
> two settings.

### The two walks

| | walks | means |
|---|---|---|
| `take <name>` | **the whole tree** | **"get me that specific thing, wherever it is"** |
| `loot` | **the top level** | **"pick up everything here" — and the boxes bring their contents** |

**One sentence: what goes wrong if `loot` walks the tree?**

> **ANSWER — measured in play:**
>
> ```
> [script] > loot
>   You take Iron-bound Chest.
>   There is nothing like that here.
>   There is nothing like that here.
>   There is nothing like that here.
> ```
>
> The tree walk queues one take per item **including the ones inside the chest**. Pre-order takes
> the chest first; it leaves the room with its contents inside it; the remaining takes search a
> room the items are no longer in.
>
> **And worth knowing before you grade: `mvn test` still passes 183/183 with `loot` walking the
> tree.** The failed takes simply do nothing, so the inventory assertions still hold. The one line
> that catches it is the macro's size — **2 with the top-level walk, 4 with the tree walk**, both
> measured. A student who notices the suite is silent here has found a real gap in my tests.

### Leaves

**How many Leaf classes did you change this week?** **0**

> **ANSWER** — verified byte-identical across the sprint: `Potion`, `Armor`, `Treasure`,
> `BasicWeapon`, `Hourglass`, `WeaponDecorator` and the three concrete decorators. `Potion.java`:
> **0 lines**.

**One sentence on what that number says about the pattern.**

> **ANSWER** — a Composite can be added to an existing type hierarchy **without any leaf learning
> that a tree exists**. One new class and one default method on the Component, paid once.

### Retro line

| Pattern | Gave | Took |
|---|---|---|
| Iterator | **one walk; callers stopped counting collections; a latent `totalLoot()` bug closed** | **callers that need to know *where* cannot use it — three of six files were left over** |
| Composite | **a chest became a thing you can carry, nest and weigh; the second collection disappeared** | **`add()` is not on the Component, so uniformity is partial; the snapshot needed a deeper copy** |

> **ANSWER** — accept anything defensible. The strongest answers name the **snapshot's fourth
> growth** as Composite's cost, because that is the one nobody warns you about: a tree needs a
> copy keyed by identity where a flat list needed a shallow one.

**And: the composite walk yields a container before its contents. Name the player-facing bug
that comes back if you reverse it.**

> **ANSWER** — `take <chest name>` matches the first item whose name fits, so with post-order it
> matches something **inside** the chest first, and *"you cannot pick up the chest"* comes
> straight back. Pre-order is not an aesthetic choice; it is the fix.