# Week 15 — MVC: Tidy the Debt, Then Put a Window on It

Version 0.15.0. This is the Week 14 reference with JavaFX added to `pom.xml` and an
environment-check window. No game code has changed yet; `mvn test` is 214/214.

## Part 0: before anything else

```bash
mvn javafx:run
```

A small window should say `DungeonForge 0.15.0` and which JavaFX it found. If it does not open,
stop and ask: every GUI story depends on it. The text game still runs as always:
`mvn -q exec:java`.

## What you were given

| File | What it is |
|---|---|
| `docs/sprint-12-plan.md` | Six stories, their acceptance criteria and sub-tasks. Start here. |
| `docs/evidence.week15.md` | The measurements. Each section says which tree to run it on. |
| `scripts/walkthrough15.txt` | A 107-command game that wins on the default seed, once US-12.1 and US-12.3 are done. |
| `scripts/compass.jsh` | Counts doors that lead back the wrong way, and levels no map could draw. |
| `scripts/meter.jsh`, `dice.jsh`, `transcript.jsh` | One measurement each; see the evidence sheet. |
| `scripts/verify_wk15.sh` | 55 acceptance checks. 2 pass on the starter; 55 when you are done. |

## The order

1. `mvn test` → 214. `mvn javafx:run` → a window.
2. US-12.1 → 220. US-12.2 → 227. US-12.3 → 235. *(the debt)*
3. US-12.4 → 257. US-12.5 → 272. US-12.6 → 282. *(the window)*
4. `bash scripts/verify_wk15.sh` → `55 / 55`, and win the game once in the window.

## Running the window from an IDE

Run `dungeonforge.gui.Launcher`, not `DungeonForgeApp`. The JDK refuses to start a class that
extends `Application` straight from a plain classpath ("JavaFX runtime components are
missing"); `Launcher` is the usual way round it. The class exists from US-12.5 on.
