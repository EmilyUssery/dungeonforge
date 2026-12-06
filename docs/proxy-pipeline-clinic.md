# The Pipeline / Proxy Clinic — Week 14, Part D

Four questions, 10 points. 🔨 means you change code, measure, and **put it back**
(`git checkout -- src`). 🔎 means you read code and count. Unmarked means you think.
Do this after US-11.3 is green. Every number needs its command.

```bash
WALK() { java -cp target/classes dungeonforge.Main < scripts/walkthrough14.txt 2>/dev/null; }
```

---

## D1 — Order is a rule · 3 pts 🔨

`DamagePipeline.standard()` lists four steps. Nothing in Java stops you listing them in another
order.

**D1.1** *Before you run anything.* An **enraged** monster (×1.5) with attack **10** hits a
player with **DEF 3** in melee. Write the five numbers `trace()` returns for the standard order.
Then write them for a pipeline where `DefenseStep` is moved to the **front**.

> Standard order (multiplier, ranged, defense, floor): `10 → 15 → 15 → 12 → 12`, so the player loses 12. Defense moved to the front: `10 → 7 → 11 → 11 → 11` (7 × 1.5 = 10.5, rounded to 11), so the player loses 11. Same rules, different answer, just because of the order.

**D1.2** Now move `.then(new DefenseStep())` to the front of `standard()` and run:

```bash
mvn -q test 2>&1 | grep 'ERROR\]   ' | sed 's/:[0-9].*//'
WALK | grep -c 'you for'
WALK | grep -o 'you for [0-9]*' | awk '{s+=$3} END{print s}'
WALK | grep 'DEF' | tail -1 | cut -c1-24
```

Paste the failing tests and the three results. Put the code back.

> With `DefenseStep` first, 2 tests failed: `defenseComesOffAfterTheMultipliersAndBeforeTheFloor` and `theStandardPipelineListsItsRulesInOrder`. Walkthrough: 7 blows, 10 total damage (8 with the normal order), status line starts `Delver  HP 80/80  ATK`. Code put back.

**D1.3** Which order is correct?

> The normal order is correct: defense comes after the multipliers. An enraged monster swings harder, and that full swing is what hits the armor; then armor blocks its points off whatever actually lands.

**D1.4** In Week 13's `Combat`, where was this same decision made, and who made it?

> Just how the code happened to be typed. In Week 13 the rules sat inside the melee and ranged `case` arms of `Combat`, so the order was whichever line came first. Nobody decided it on purpose; it was pretty random. Now the order is written in one place, `DamagePipeline.standard()`, and tests guard it.

---

## D2 — Why the floor is last · 2 pts 🔨

**D2.1** Swap the last two lines of `standard()` so `MinimumDamageStep` runs **before**
`DefenseStep`. Run:

```bash
mvn -q test 2>&1 | grep -c 'ERROR\]   '
WALK | grep -c 'you for -'
WALK | grep 'you for -' | head -1
WALK | grep 'DEF' | tail -1 | cut -c1-24
```

Paste the four results. Put the code back.

> With `MinimumDamageStep` before `DefenseStep`: 4 tests failed (`aBlowSmallerThanTheDefenseStillCostsOne`, `armorTakesExactlyItsDefenseOffEveryBlowThatClearsTheFloor`, `defenseComesOffAfterTheMultipliersAndBeforeTheFloor`, `theStandardPipelineListsItsRulesInOrder`). Walkthrough: 3 negative hits; the first was `Barrow Wight hits you for -2.`; status line `Delver  HP 80/80  ATK`. Code put back.

**D2.2** The log says a Ghoul hit you for −5. Did you gain 5 HP? Find the line that answers that
and quote it.

> No. The status line still says HP 80/80 (full health, not more). `Entity.takeDamage` stops it: `hp = Math.max(0, hp - Math.max(0, amount));` turns any negative amount into 0 before subtracting, so a −2 hit does nothing; it only looks wrong in the log.

**D2.3** `MinimumDamageStep` is an *invariant* ("a blow that lands costs at least 1"), not a
*modifier*. What in the code guarantees it stays last? Be exact.

> Nothing in Java forces it: when I moved it, the code still compiled and the game ran. Only two things keep it last: the order of the `.then(...)` lines in `DamagePipeline.standard()`, where `.then(new MinimumDamageStep())` is written last, and the tests that fail when someone moves it (`theStandardPipelineListsItsRulesInOrder` and `aBlowSmallerThanTheDefenseStillCostsOne`).

---

## D3 — Pipeline or Chain? · 2 pts

Head First's appendix describes **Chain of Responsibility**: each handler either deals with the
request or passes it to the next one. Our damage code is its cousin, a **pipeline**: every step
runs, and each one transforms the amount.

**D3.1** Fill in the table.

| | Classic chain | `DamagePipeline` |
|---|---|---|
| Who decides whether the next handler runs? | | |
| How many handlers act on one request? | | |
| What does a handler return? | | |

> (Think customer support vs a car wash.)
> 
> | | Classic chain | `DamagePipeline` |
> |---|---|---|
> | Who decides whether the next handler runs? | Each handler decides for itself: handle it and stop, or pass it on | The pipeline's loop in `resolve()`; no step can stop it, every step always runs |
> | How many handlers act on one request? | Usually one, the first that can handle it | All of them, in order |
> | What does a handler return? | Either the result (handled) or it passes the request on | The new damage amount, which is handed to the next step |
> 
> Evidence: `everyStepSeesEveryHitBecauseThisIsAPipelineAndNotAChain` adds a step at the end and it sees every hit.

**D3.2** Read `CommandParser.parse()` (Week 7). It checks: blank input → unknown verb → verb not
allowed in this state → build the command. Which family is *that*, and what is your evidence?

> It looks like it could be both, because the checks always come in the same order like a pipeline. But it is really a chain (the Chain of Responsibility family): each check can stop everything and answer on its own, and then the later checks never run. Evidence: blank input returns a message straight away and never reaches the unknown-verb or state checks; a verb not allowed in this state is refused before any command is built.

**D3.3** Suppose `DefenseStep` were allowed to stop the pipeline when it reduced a blow to zero
or less. Name the rule that would silently stop holding.

> The minimum-damage rule: "a blow that lands always costs at least 1". `MinimumDamageStep` comes after `DefenseStep`, so if defense stopped the pipeline at 0 or below, the floor would never run and a weak hit against strong armor would cost 0. Nothing would crash; the rule would just quietly stop being true. (The step before it, the multiplier, has already run, so only the steps after defense get skipped.)

---

## D4 — Three wrappers and one hole · 3 pts 🔎🔨

You have now written three classes that hold another object and stand in front of it.

**D4.1** 🔎 Fill in the table from the code, not from memory.

| | `WeaponDecorator` (Wk 9) | `LegacyBestiaryAdapter` (Wk 12) | `LockedChest` (Wk 14) |
|---|---|---|---|
| Same interface as what it wraps? | | | |
| What does it do to a call? | | | |
| Who creates it? | | | |
| Can you stack several? | | | |

> (The decorator adds, the adapter translates, the proxy guards.)
> 
> | | `WeaponDecorator` (Wk 9) | `LegacyBestiaryAdapter` (Wk 12) | `LockedChest` (Wk 14) |
> |---|---|---|---|
> | Same interface as what it wraps? | Yes: is a `Weapon`, wraps a `Weapon` | No: is a `MonsterSource`, wraps a `LegacyBestiary` | Yes: is an `Item`, wraps a `Chest` (also an `Item`) |
> | What does it do to a call? | Adds to the answer (more damage, a name prefix, value bonus), then passes it on | Translates the old bestiary's format into what the game expects | Guards: while locked it blocks some calls (`children()` empty, value 0) and passes others straight through (name, weight) |
> | Who creates it? | The theme kits and `EnchantmentRegistry` (the `enchant` command) | `GameSession` | `BossRoomPopulator` |
> | Can you stack several? | Yes: `WinterfellThemeKit` builds `new FrostWeapon(new VampiricWeapon(new BasicWeapon(...)))` | No: there is one old bestiary to translate | No: its constructor needs a real `Chest`, and a `LockedChest` is not a `Chest` |

**D4.2** A `boolean locked` field inside `Chest`, checked in `Chest.children()`, would also have
been exactly one `if`. Run this and then say what the proxy bought that the boolean would not,
and what the boolean would have spared you.

```bash
git diff --stat <starter-sha> -- src/main/java/dungeonforge/items/Chest.java | wc -l
find src/main/java -name '*.java' -exec python3 scripts/codeonly.py {} \; | grep -c 'instanceof Chest'
```

> `git diff --stat` on `Chest.java` printed **0** lines: the proxy never touched `Chest`. `instanceof Chest` appears **3** times. What the proxy bought: every ordinary chest in the game has no lock code at all; the lock exists only where a chest is wrapped (the boss room), and `Chest` stays simple. What the boolean would have spared me: a locked chest would still be a `Chest`, so those 3 `instanceof Chest` checks would just work. With the proxy they don't recognize it, which is why `getChests` dropped to 0 and `TurnSnapshot` needed `memento()`.

**D4.3** 🔨 Add this to `LockedChest` and run the tests:

```java
public Chest getSubject() { return subject; }
```
```bash
mvn -q test 2>&1 | grep 'ERROR\]   ' | sed 's/:[0-9].*//'
```

Paste what fails. Then write the two lines of code a `TakeCommand` could now use to empty a locked
hoard. Put the code back.

> With `getSubject()` added, 1 test failed: `theProxyNeverHandsOutTheRealChest` ("getSubject would be a hole in the lock"). Two lines a `TakeCommand` could then use to empty a locked hoard without a key:
> 
> ```java
> for (Item loot : lc.getSubject().getContents()) player().addItem(loot);
> lc.getSubject().getContents().clear();
> ```
> 
> The chest would still say locked, but it would be empty. A proxy must never hand out the object it protects. Code put back.

**D4.4** `TurnSnapshot` needed the contents to make undo work, and it was not given them. What
was it given instead, and why is that safer?

> It was given a `memento()` instead: a small `Runnable` that the `LockedChest` makes for itself, which puts the lock and the contents back exactly as they were when undo runs it. That is safer because `TurnSnapshot` can restore the chest but can never read, list or take what is inside, so the lock still cannot be bypassed. Only `LockedChest` itself ever touches the real chest (like a safe with a reset button: the cleaner can reset it but cannot open it).

---

## Turning it in

Commit `docs/proxy-pipeline-clinic.md` with your answers. Before you do, run
`git status --short src` and confirm it prints nothing: every 🔨 experiment is reverted.
