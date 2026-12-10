#!/usr/bin/env bash
# Week 15 acceptance check. Run from the project root:  bash scripts/verify_wk15.sh
# Every line is one acceptance criterion from docs/sprint-12-plan.md. Nothing is hidden: each
# check is a grep, a measurement, or a named test, and you can run any of them by hand.
set -u
J=src/main/java/dungeonforge
G=$J/gui
pass=0; total=0
ok()  { total=$((total+1)); if [ "$2" = "$3" ]; then pass=$((pass+1)); printf 'PASS  %s\n' "$1"; else printf 'FAIL  %s   (wanted %s, got %s)\n' "$1" "$3" "$2"; fi; }
code() { [ -f "$1" ] && python3 scripts/codeonly.py "$1" || true; }
n()   { grep -c -- "$1" || true; }
has() { [ -f "$1" ] && echo yes || echo no; }
tested() { # did this test method run and pass?
  if grep -hs "<testcase name=\"$1\"" target/surefire-reports/TEST-*.xml | grep -q '/>'; then echo passed; else echo missing-or-failed; fi; }

echo "== building and testing (this is the slow part) =="
# clean: an unzipped overlay keeps its files' original dates, and an incremental build can
# then skip a changed file because its .class looks newer than its .java.
mvn -q clean test > /tmp/verify_wk15_mvn.log 2>&1; mvnrc=$?
tests=$(grep -h "Tests run:" target/surefire-reports/*.txt 2>/dev/null | awk -F'[:,]' '{s+=$2; f+=$4+$6} END{print s+0" run, "f+0" failed"}')
compass=$(jshell --class-path target/classes scripts/compass.jsh 2>/dev/null | grep doors)
java -cp target/classes dungeonforge.Main < scripts/walkthrough15.txt > /tmp/verify_wk15_walk.txt 2>/dev/null

echo "== US-12.1 the map agrees with the compass =="
ok "US-12.1 AC1  every door leads back the opposite way"            "$(tested everyDoorLeadsBackTheOppositeWay)" passed
ok "US-12.1 AC1  no door anywhere leads back the wrong way"         "$(echo "$compass" | grep -o 'wrong-way-back [0-9]*')" "wrong-way-back 0"
ok "US-12.1 AC2  rooms are placed, one per square"                  "$(tested everyRoomIsPlacedAndNoTwoShareASquare)" passed
ok "US-12.1 AC3  every door is one square away"                     "$(tested everyDoorIsExactlyOneSquareAwayInItsDirection)" passed
ok "US-12.1 AC3  an impossible door fails loudly"                   "$(tested aShapeThatInsistsOnAnImpossibleDoorFailsLoudly)" passed
ok "US-12.1 AC4  the ring is a loop"                                "$(tested theRingIsALoopYouCanWalkAllTheWayRound)" passed
ok "US-12.1 AC4  an odd ring hangs one room off the side"           "$(tested anOddRingKeepsItsLoopAndHangsTheSpareRoomOffTheSide)" passed
ok "US-12.1 AC5  the cave still has shortcuts"                      "$(tested theCaveHookAddsEdgesBeyondASpanningTree)" passed
ok "US-12.1 AC6  every level of 50 worlds can be drawn"             "$(echo "$compass" | grep -o 'undrawable [0-9]*')" "undrawable 0"

echo "== US-12.2 the small debts =="
ok "US-12.2 AC1  the console prompts before every line"             "$(tested theConsoleShowsAPromptBeforeEveryLineItReads)" passed
ok "US-12.2 AC1  and stops after quit"                              "$(tested theConsoleStopsPromptingWhenTheSessionStops)" passed
ok "US-12.2 AC2  dice round once, not per die"                      "$(tested diceAverageIsRoundedDownOnceNotOncePerDie)" passed
ok "US-12.2 AC2  a minus bonus is subtracted"                       "$(tested aMinusBonusIsSubtractedNotMistakenForTheSides)" passed
ok "US-12.2 AC3  the Week 12 dice test now expects 10"              "$(grep -c 'assertEquals(10, byId(defs, "crypt_warden")' src/test/java/dungeonforge/AdapterFacadeTest.java)" 1
ok "US-12.2 AC4  the warning comes back after recovery"             "$(tested theDamageWarningComesBackAfterThePlayerRecovers)" passed
ok "US-12.2 AC4  but not on every hit"                              "$(tested theDamageWarningDoesNotRepeatWhileThePlayerStaysLow)" passed
ok "US-12.2 AC5  Chest.totalValue is gone"                          "$(code $J/items/Chest.java | n 'totalValue(')" 0

echo "== US-12.3 the delve can be won =="
ok "US-12.3 AC1  opening the hoard wins and pays"                   "$(tested openingTheHoardWinsAndPaysOutWhatIsInIt)" passed
ok "US-12.3 AC1  DELVE_SURVIVED has a publisher"                    "$(code $J/commands/GameContext.java | n 'EventType.DELVE_SURVIVED')" 1
ok "US-12.3 AC2  any other lock does not win"                       "$(tested openingAnyOtherLockDoesNotWin)" passed
ok "US-12.3 AC3  a hoard in the pack can be opened"                 "$(tested aHoardPickedUpStillLockedCanBeOpenedFromThePack)" passed
ok "US-12.3 AC4  three endings, three messages"                     "$(tested deadQuitAndWonAreThreeDifferentEndings)" passed
ok "US-12.3 AC5  no undo after victory"                             "$(tested afterVictoryTheGameDoesNotGoOnAndCannotBeUndone)" passed
ok "US-12.3 AC6  the walkthrough wins"                              "$(n 'VICTORY' < /tmp/verify_wk15_walk.txt)" 1

echo "== US-12.4 a model the view can watch (Observer) =="
ok "US-12.4 AC1  one TURN_ENDED per turn"                           "$(tested everyTurnEndsWithExactlyOneTurnEndedEvent)" passed
ok "US-12.4 AC2  a silent event adds no transcript line"            "$(tested anEventThatPrintsNothingAddsNothingToTheTranscript)" passed
ok "US-12.4 AC3  one refresh per turn"                              "$(tested theViewModelRefreshesOncePerTurnNotOncePerEvent)" passed
ok "US-12.4 AC3  listeners survive garbage collection"              "$(tested theReadOnlyListsAreTheSameObjectEveryTimeSoListenersSurvive)" passed
ok "US-12.4 AC4  the log is the transcript"                         "$(tested theLogSaysExactlyWhatTheTranscriptSays)" passed
ok "US-12.4 AC5  actions are the state's verbs"                     "$(tested actionsAreTheStatesVerbsWithoutTheDirections)" passed
ok "US-12.4 AC6  doors only where the state allows moving"          "$(tested theMapOffersADoorToEachNeighbourButOnlyWhenTheStateLetsYouMove)" passed
ok "US-12.4 AC6  the map changes only when it changed"              "$(tested theMapIsReplacedOnlyWhenSomethingOnItChanged)" passed
ok "US-12.4 AC7  the pack is a tree"                                "$(tested thePackIsATreeAndAChestInItOpensLikeAFolder)" passed
ok "US-12.4 AC8  the view model never changes the game"             "$(tested theViewModelObservesTheGameAndNeverChangesIt)" passed

echo "== US-12.5 the window is a composite =="
ok "US-12.5 AC1  every fx:id has a fitting @FXML field"             "$(tested everyFxIdInTheLayoutHasAnFxmlFieldOfAFittingType)" passed
ok "US-12.5 AC1  every @FXML field is in the layout"                "$(tested everyFxmlFieldIsNamedInTheLayout)" passed
ok "US-12.5 AC1  no reserved fx:id"                                 "$(tested noFxIdUsesTheTwoNamesFxmlLoaderReserves)" passed
ok "US-12.5 AC1  one tree, four regions"                            "$(tested theWindowIsOneTreeWithEveryRegionFilled)" passed
ok "US-12.5 AC3  an arrow key is the word north"                    "$(tested anArrowKeyWalksExactlyWhereTheWordWould)" passed
ok "US-12.5 AC3  every key is a console word"                       "$(tested everyKeyIsAWordTheConsoleAlreadyKnows)" passed
ok "US-12.5 AC5  a click finds its square at any size"              "$(tested aClickOnASquareFindsThatSquareAtAnyWindowSize)" passed
ok "US-12.5 AC6  the view never reaches into the model"             "$(tested theViewKnowsTheViewModelAndTheControllerAndNothingElse)" passed
ok "US-12.5 AC7  the GUI wrote no Command"                          "$(tested theGuiAddedNoCommandOfItsOwn)" passed
ok "US-12.5 AC8  Launcher.java exists"                              "$(has $G/Launcher.java)" yes

echo "== US-12.6 the controller and the look are strategies =="
ok "US-12.6 AC1  one controller interface"                          "$(tested bothControllersAreTheSameKindOfThing)" passed
ok "US-12.6 AC2  a replay ignores typing"                           "$(tested aReplayPlaysTheScriptInOrderWhateverThePlayerTypes)" passed
ok "US-12.6 AC2  under replay the arrows mean next"                 "$(tested underReplayTheArrowsMeanNextAndNotNorth)" passed
ok "US-12.6 AC3  the view knows only the interface"                 "$(tested theViewHoldsControllersOnlyThroughTheInterface)" passed
ok "US-12.6 AC4  replay is offered only when asked"                 "$(tested theAppOffersReplayFirstOnlyWhenAskedTo)" passed
ok "US-12.6 AC5  the painter delegates each square"                 "$(tested thePainterDecidesWhereAndTheRendererDecidesHow)" passed
ok "US-12.6 AC6  fog hides what you have not seen"                  "$(tested fogShowsWhereYouHaveBeenAndTheDoorsOutAndNothingElse)" passed
ok "US-12.6 AC7  a replayed game wins, log == transcript"           "$(tested replayingTheWalkthroughWinsAndTheWindowSaysWhatTheConsoleSays)" passed
ok "US-12.6 AC7  take over on the same session"                     "$(tested aPlayerCanTakeOverAReplayHalfwayBecauseBothDriveOneSession)" passed

echo "== the suite =="
ok "mvn test exits clean"                                           "$mvnrc" 0
ok "282 tests, none failing"                                        "$tests" "282 run, 0 failed"
echo
echo "$pass / $total"
