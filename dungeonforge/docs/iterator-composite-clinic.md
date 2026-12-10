# The Iterator / Composite Clinic — Week 14, Part D

Ten points. Graded on **measurement and precision**, not prose. The rule from Week 9 still
holds: **a number without the command that produced it earns half marks.**

> Every number below was produced by running something against the finished build. Answers are in
> **ANSWER** blocks; where a different answer earns full marks, it says so.

---

## D1 — The class that was right and then was wrong · 3 pts 🔎

**Step 1.** `git log --oneline` your own branches. Find the commit where you created
`RoomContentsIterator` and the commit where you deleted it. **How many commits apart?** **2–4**

> **ANSWER** — student-specific, and no marks ride on the number. One commit for US-10.1, one or
> two for US-10.2, one for US-10.3. The step exists to make them look at their own history and
> notice the class had a short, complete life.

**Step 2.** Nothing was wrong with that class. Write down, in one sentence, **what changed about
the data** that made a correct class the wrong class.

> **ANSWER** — `Chest` became an `Item` (US-10.2), so a room's contents went from **two flat
> lists to a tree**, and a walk written for two flat lists can reach a chest's contents but never
> the chest itself.
>
> Full marks requires naming the **data**, not the code. "I wrote a better iterator" earns
> nothing — the old one was not worse, it was answering a question about a structure that stopped
> existing.

**Step 3.** Run US-10.1's tests against the finished build.

**Command:** `mvn test -Dtest=IteratorCompositeTest` **Result:** `Tests run: 24, Failures: 0`

> **ANSWER** — any command that runs the file is fine; `mvn test` (183 passing) also earns it.
> What matters is that they ran something and pasted the output.

**Step 4 — the one worth the points.** Those tests were written against a class that no longer
exists, and they never changed. **What were they asserting?**

> **ANSWER — and the question's premise is wrong, which is worth bonus marks to catch.**
>
> **Three of the seven never changed. Four did.** Measured:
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
> The three that survived assert the **iterator's contract** — `remove()` before `next()` throws,
> `TakeCommand` has one search path, `totalLoot()` counts the floor.
>
> The four that moved assert **how many things are in a room**, and the composite legitimately
> changed that answer: a chest is now one of the things. `take <chest>` depends on exactly that.
>
> **Full marks** for "the contract, not the implementation." **Bonus** for any student who says
> *"actually, some of them did change, and here's which."* That student measured instead of
> reading the question.

**Step 5.** Write one sentence a future you could use as a rule, beginning *"A test should assert
…"*.

> **ANSWER** — *"A test should assert the contract a caller depends on, not the shape of the data
> that happens to satisfy it today."*
>
> Accept any wording that puts contract above structure. The sharper version, if someone gets
> there: *a test that asserts a contract survives a reimplementation; one that asserts a shape
> does not, and should not.*

---

## D2 — Transparency versus safety · 3 pts

**Step 1.** Paste the declaration of `children()` from your `Item`.

```java
default java.util.Iterator<Item> children() {
    return java.util.Collections.emptyIterator();
}

/** True when this item can contain others. One call, no instanceof at the call site. */
default boolean isContainer() { return children().hasNext(); }
```

> **ANSWER** — the second method is not required by the question but students who paste it have
> noticed that `isContainer()` is what keeps `instanceof` out of their callers.

**Step 2.** Head First p. 364 puts `add()` on the Component. Write the two-line version of what
`Potion.add(x)` would have to do in that design.

```java
public void add(Item item) {
    throw new UnsupportedOperationException("a potion holds nothing");
}
```

> **ANSWER** — the message is optional. What matters is `throw`, and that they recognise a leaf
> has no honest implementation to offer.

**Step 3.** Fill this in:

| | our version | Head First's |
|---|---|---|
| `item.add(thing)` compiles? | **no** | **yes** |
| `potion.add(thing)` throws at run time? | **n/a — it will not compile** | **yes** |
| a caller putting something away needs | **to know it holds a `Chest`** (a cast or `instanceof`) | **nothing** |

> **ANSWER** — the middle cell is the one students get wrong. "No" is not right; the call does not
> exist, which is a different and better situation than "it does not throw."

**Step 4.** In Week 12 you met the same trade twice — `Arrays.asList(...).add()` and
`EnumerationIterator.remove()`. **Which column were those in?** **Head First's — transparency.**

> **ANSWER** — both declare the full interface and throw on the parts they cannot honour. Worth
> saying out loud: **the JDK chose transparency**, which is a real argument for it and not a
> footnote.

**Step 5 — the one worth the points.** You are shipping this as a library. A thousand strangers
will write against `Item`. **Which column do you pick, and does your answer change?** Two
sentences, and the second one has to name what changed.

> **ANSWER** — either column earns full marks **with** a reason, and the second sentence must name
> what differs between the two settings.
>
> Strong version: *"Transparency, because strangers are buying a uniform interface and a
> documented `UnsupportedOperationException` is an idiom they already know from `Arrays.asList`.
> Safety here, because one team owns every caller and a compile error costs less than a run-time
> one."*
>
> **Zero** for a preference with no reason. **Half** for a reason that does not distinguish the
> two settings — "transparency is cleaner" is not an answer to this question.

---

## D3 — Why `remove()` could not throw · 2 pts 🔨

**Step 1.** Head First's composite iterator throws on `remove()` (p. 368). Paste your
`CompositeIterator.remove()`.

```java
@Override
public void remove() {
    if (lastUsed == null) throw new IllegalStateException("remove() before next()");
    // If the element we just handed out was a container, we are standing inside it. Climb
    // out before deleting it, or the walk would continue through a box that is gone.
    if (descendedInto != null && stack.peek() == descendedInto) stack.pop();
    lastUsed.remove();
    lastUsed = null;
    descendedInto = null;
}
```

> **ANSWER** — the load-bearing line is `lastUsed.remove()`: it **delegates to whichever level's
> iterator produced the element**, which is by definition the collection the element lives in.
> Students who kept a reference to that iterator have understood the design; students who tried
> to track a list and an index have usually got the container case wrong.

**Step 2 — the experiment.** Replace its body with
`throw new UnsupportedOperationException();` and run `mvn test`.

**How many tests fail?** **9** (1 failure, 8 errors) **Name two.** see below

> **ANSWER — measured, all nine:**
>
> ```
> CommandTest.aMacroPicksUpEverythingAndUndoPutsItAllBack
> IteratorCompositeTest.carriedWeightSumsWhatYouAreHoldingAndStopsWhenItIsTooMuch
> IteratorCompositeTest.lootTakesTheTopLevelBecauseTheBoxCarriesItsOwnContents
> IteratorCompositeTest.removeBeforeNextIsAnErrorRatherThanAGuess
> IteratorCompositeTest.removeTakesTheItemOutOfWhicheverCollectionItWasIn
> IteratorCompositeTest.removingAContainerStopsTheWalkDescendingIntoIt
> IteratorCompositeTest.undoRestoresANestedContainersContents
> IteratorCompositeTest.undoRestoresWhatWasInsideAContainer
> IteratorCompositeTest.youCanPickUpTheChestTheGameToldYouAboutAndAlsoReachInsideIt
> ```
>
> Any two. The interesting one to point at is `removeBeforeNextIsAnErrorRatherThanAGuess`, which
> fails with *"expected `IllegalStateException` but was `UnsupportedOperationException`"* — it was
> asserting a **specific** failure and got a different one. The eight that merely error were
> going about their business and walked into it.
>
> Note also **where** they fail: six of them at `run:59`, which is the turn sequence. Every one of
> those is a command that needed to take something.

**Put it back.**

**Step 3.** `TakeCommand` is the caller that forced this. **If `remove()` threw, what would
`TakeCommand` have to do instead?** One sentence.

> **ANSWER** — it would have to find out **which collection** the item was in, in order to delete
> it from there.
>
> Full marks requires naming the knowledge, not just "do it manually." The knowledge is the point.

**Step 4.** That answer is the exact thing the iterator was introduced to stop. Write the rule in
one sentence, beginning *"Whether an iterator supports removal is a question about …"*.

> **ANSWER** — *"Whether an iterator supports removal is a question about its callers, not about
> taste."*
>
> Accept any wording that puts the decision in the requirement. Head First's menu is printed and
> never modified, so theirs can throw; ours serves `TakeCommand`, and taking an item **is**
> removing it. Neither is better engineering — they have different callers.

---

## D4 — The two walks and the leaves · 2 pts

**Step 1.**

| | walks | one example of something it must find |
|---|---|---|
| `take <name>` | **the whole tree** | **a vial that is inside a chest** |
| `loot` | **the top level** | **the chest itself, which brings its contents** |

**Step 2.** Change `loot` to walk the tree. Run it in a room with a chest holding two items.

**What happens, and why?** **The chest is taken, then every remaining take fails.**

> **ANSWER — measured, in play:**
>
> ```
> [script] > loot
>   You take Iron-bound Chest.
>   There is nothing like that here.
>   There is nothing like that here.
>   There is nothing like that here.
> ```
>
> The tree walk queues one take per item **including the three inside the chest**. Pre-order means
> the chest goes first; it leaves the room with its contents still inside it; the next three takes
> search a room the items are no longer in.
>
> **And here is the part worth bonus marks: `mvn test` still passes 183/183.** Measured. The
> experiment is only visible **in play**. `lootTakesTheTopLevelBecauseTheBoxCarriesItsOwnContents`
> asserts the inventory ends up with 2 items and the chest still holds 2 — and both are still true
> after the tree walk, because the failed takes simply did nothing.
>
> The assertion that *would* catch it is the macro's size, and it is one line:
>
> ```java
> assertEquals(2, ((MacroCommand) loot).size());   // top-level: 2.  tree walk: 4.
> ```
>
> Measured both ways: **2 and 4.** A student who notices the suite is silent here — and better,
> who writes that line — has found a real gap in the instructor's tests. Give them the marks.

**Put it back.**

**Step 3.** `git diff --stat` the whole sprint.

**How many Leaf classes did you change?** **0** **How many lines of `Potion.java`?** **0**

> **ANSWER** — verified byte-identical across the sprint: `Potion`, `Armor`, `Treasure`,
> `BasicWeapon`, `Hourglass`, `WeaponDecorator` and the three concrete decorators.

**One sentence on what those numbers say.**

> **ANSWER** — a Composite can be added to an existing type hierarchy **without any leaf learning
> that a tree exists**. That is the economics of the pattern: the cost is one new class and one
> default method on the Component, and it is paid once.

**Step 4 — the sentence to take into the final.**

| Pattern | What it is actually for |
|---|---|
| Iterator | **giving one piece of code sequential access to a collection without exposing its representation** |
| Composite | **letting one piece of code treat a thing and a tree of things the same way** |

**And: which of the two did your codebase genuinely need this week, and which was mostly setup
for the other? Defend it with a number from Part 3.**

> **ANSWER — both answers earn full marks with a number attached.**
>
> **For Composite:** it fixed the player-facing defect (`take iron-bound` went from *"There is
> nothing like that here"* to working) and it removed the second collection that three files were
> working around. From Part 3: **files knowing a room has two containers, 6 → 0** — and Iterator
> only got that to 4. The last four needed the structure gone.
>
> **For Iterator:** it closed the `totalLoot()` bug and took `TakeCommand` from **2 search methods
> to 0**, and it did both **before Composite existed**. A student who cites the 2 → 0 and argues
> that Composite would have been unusable without a walk that could reach into it has made the
> case properly.
>
> **Zero** for either answer with no number. The whole clinic is built to make that impossible to
> get away with.

---

## Turning it in

Commit `docs/iterator-composite-clinic.md` with D1–D4 complete, the failure list in D3 Step 2
pasted verbatim, and **both experiments put back** — `CompositeIterator.remove()` working and
`loot` walking the top level.

> **Check both, and check them separately.** A student who leaves `remove()` throwing has a red
> build and will notice. A student who leaves `loot` walking the tree has a **green** build —
> 183/183 — and will not. Run `--script` with a `loot` in it, or diff `CommandParser.java`.