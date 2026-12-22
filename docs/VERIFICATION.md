# NChess verification

[Remaining checks](#remaining-checks)

[Product specification](SPECIFICATION.md) · [Handbooks](README.md)

Each outcome refines a rule. **Complete** means the cited check demonstrated that outcome within the stated scope. **Partial** identifies the missing boundary. **Missing** indicates an absent check. **Unassessed** means no current assessment is available. The final column records scope or the next check. Assessments reflect the reviewed development baseline through 22 December 2026. Reassess affected outcomes whenever behavior, dependencies or evidence change.

Run JVM checks with `./mvnw test`. For native checks use the [desktop probes](../scripts/desktop/README.md) and [launcher procedure](../README.md#build-and-launch). The desktop probes were exercised on Linux ARM64 with Java 25, JavaFX 27, a virtual display and isolated network. The menu observation applies to the Linux window menu.

## Finding a test

Search this project for the rule ID before the slash. JUnit Jupiter tests
carry a method-level `@Tag` for each requirement they exercise. Select that
tag in the test runner to run the corresponding methods. Check the actual
test counts and skipped cases. A tag identifies a check and says nothing
about whether it passed or whether other parts of the rule are covered.

For example, search for `SAVE-02` or run `./mvnw -Dgroups=SAVE-02 test`.
The desktop probes and Python checks use `verifies:` comments with rule
or outcome IDs. Run them separately using the desktop instructions.
The [native menu check](OPERATIONS.md#check-an-installation)
must pass on each target. Firing the menu action alone cannot prove placement.

## Assessments

[Desktop](#desktop) · [Settings](#settings) · [Profile](#profile) · [Game](#game) · [Board](#board) · [Clock](#clock) · [Takeback](#takeback) · [Checkpoints](#checkpoints) · [Replay](#replay) · [Archive](#archive) · [Pgn](#pgn) · [Position](#position) · [Study](#study) · [Analysis](#analysis) · [Search](#search) · [Personal-review](#personal-review) · [Openings](#openings) · [Lesson-packages](#lesson-packages) · [Italian](#italian) · [Tactics](#tactics) · [Endings](#endings) · [About](#about)

### Desktop

[Check the desktop installation](SPECIFICATION.md#desktop) · [Code and checks](#desktop-checks)

| Outcome | Status | Observable effect | Evidence | Scope or remaining check |
| --- | --- | --- | --- | --- |
| APP-01/A | Complete | The native window presents the title and all 64 board squares. | [DesktopChecks](../src/main/java/de/neitzel/nchess/DesktopChecks.java#L55) | — |
| APP-02/A | Complete | The packaged runtime and required resources work on the target operating system. | [Packaged smoke check](../src/main/java/de/neitzel/nchess/DesktopChecks.java#L64) | Verified on ARM64 macOS and Linux and x64 Windows Server. Repeat on each target image. |

### Settings

[Configure an engine and notation](SPECIFICATION.md#settings) · [Code and checks](#settings-checks)

| Outcome | Status | Observable effect | Evidence | Scope or remaining check |
| --- | --- | --- | --- | --- |
| PREF-01/A | Complete | The stored settings load and the missing-engine condition is visible to the model. | [AppSettingsTest](../src/test/java/de/neitzel/nchess/AppSettingsTest.java#L36) | — |
| PREF-02/A | Complete | The old move is discarded and the replacement can play. | [AppSettingsTest](../src/test/java/de/neitzel/nchess/AppSettingsTest.java#L54) | — |

### Profile

[Schedule reviews and protect progress](SPECIFICATION.md#profile) · [Code and checks](#profile-checks)

| Outcome | Status | Observable effect | Evidence | Scope or remaining check |
| --- | --- | --- | --- | --- |
| PROFILE-01/A | Complete | Early repetition does not accelerate the schedule. A miss resets it to the following day. | [PracticePlanTest](../src/test/java/de/neitzel/nchess/PracticePlanTest.java#L34) | — |
| PROFILE-02/A | Complete | Learning files have independent copies. An unrelated PGN survives and stays out of the backup. | [PracticePlanTest](../src/test/java/de/neitzel/nchess/PracticePlanTest.java#L52) | — |

### Game

[Start and finish a game](SPECIFICATION.md#game) · [Code and checks](#game-checks)

| Outcome | Status | Observable effect | Evidence | Scope or remaining check |
| --- | --- | --- | --- | --- |
| GAME-01/A | Complete | The result identifies the winner and subsequent human moves are refused. | [LocalGameSessionTest](../src/test/java/de/neitzel/nchess/LocalGameSessionTest.java#L49) | — |
| GAME-02/A | Complete | The stale reply cannot alter the new game. | [LocalGameSessionTest](../src/test/java/de/neitzel/nchess/LocalGameSessionTest.java#L61) | — |

### Board

[Move, rotate and mark the board](SPECIFICATION.md#board) · [Code and checks](#board-checks)

| Outcome | Status | Observable effect | Evidence | Scope or remaining check |
| --- | --- | --- | --- | --- |
| BOARD-01/A | Complete | Orientation changes while the position object stays the same. | [GameViewModelTest](../src/test/java/de/neitzel/nchess/GameViewModelTest.java#L29) | — |
| BOARD-02/A | Complete | The live game accepts it and shows the last move. | [DesktopChecks](../src/main/java/de/neitzel/nchess/DesktopChecks.java#L66) | — |
| BOARD-03/A | Complete | Engine arrows survive removal of user drawings. | [sh scripts/desktop/run.sh layers](../scripts/desktop/DesktopProbe.java#L1110) | — |

### Clock

[Read and pause a game clock](SPECIFICATION.md#clock) · [Code and checks](#clock-checks)

| Outcome | Status | Observable effect | Evidence | Scope or remaining check |
| --- | --- | --- | --- | --- |
| TIME-01/A | Complete | The illegal attempt consumes time. The valid move receives the increment. | [GameCheckpointTest](../src/test/java/de/neitzel/nchess/GameCheckpointTest.java#L41) | — |
| TIME-02/A | Complete | The game ends as a time-forfeit draw in this case. | [GameCheckpointTest](../src/test/java/de/neitzel/nchess/GameCheckpointTest.java#L70) | — |
| TIME-03/A | Complete | The warning follows the live clock. Opening About leaves paused balances intact. | [DesktopProbe decisions](../scripts/desktop/DesktopProbe.java#L147) | — |

### Takeback

[Return to an earlier decision](SPECIFICATION.md#takeback) · [Code and checks](#takeback-checks)

| Outcome | Status | Observable effect | Evidence | Scope or remaining check |
| --- | --- | --- | --- | --- |
| UNDO-01/A | Complete | The recorded line and both clock values return in a paused state. | [TakebackTest](../src/test/java/de/neitzel/nchess/TakebackTest.java#L112) | — |
| UNDO-02/A | Complete | Only the legal alternative clears redo. | [TakebackTest](../src/test/java/de/neitzel/nchess/TakebackTest.java#L113) | — |

### Checkpoints

[Local game checkpoints](SPECIFICATION.md#checkpoints) · [Code and checks](#checkpoints-checks)

| Outcome | Status | Observable effect | Evidence | Scope or remaining check |
| --- | --- | --- | --- | --- |
| SAVE-01/A | Complete | Restoring time and the active side | [GameCheckpointTest](../src/test/java/de/neitzel/nchess/GameCheckpointTest.java#L40) | — |
| SAVE-02/A | Complete | Rejecting invalid data and displaying the error | [sh scripts/desktop/run.sh opening](../scripts/desktop/DesktopProbe.java#L1435) | — |
| SAVE-03/A | Complete | Preserving the original target and reporting save failure | [sh scripts/desktop/run.sh saving](../scripts/desktop/DesktopProbe.java#L1460) | — |

### Replay

[Replaying a game](SPECIFICATION.md#replay) · [Code and checks](#replay-checks)

| Outcome | Status | Observable effect | Evidence | Scope or remaining check |
| --- | --- | --- | --- | --- |
| REPLAY-01/C | Complete | Occupied move cells select their positions | [DesktopChecks](../src/main/java/de/neitzel/nchess/DesktopChecks.java#L261) | — |
| REPLAY-01/S | Complete | Anfang selects the starting position | [sh scripts/desktop/run.sh startPosition](../scripts/desktop/DesktopProbe.java#L737) | — |
| REPLAY-01/A | Complete | Arrows move by one half-move | [sh scripts/desktop/run.sh arrows](../scripts/desktop/DesktopProbe.java#L754) | — |
| REPLAY-02/B | Complete | Earlier positions are read-only and preserve the played line | [GameViewModelTest](../src/test/java/de/neitzel/nchess/GameViewModelTest.java#L42) | — |
| REPLAY-02/C | Complete | Browsing keeps the clock running | [GameViewModelTest](../src/test/java/de/neitzel/nchess/GameViewModelTest.java#L42) | — |
| REPLAY-02/E | Complete | The computer can extend the game without moving the review cursor | [sh scripts/desktop/run.sh reply](../scripts/desktop/DesktopProbe.java#L786) | — |
| REPLAY-03/E | Complete | An empty game disables replay | [sh scripts/desktop/run.sh empty](../scripts/desktop/DesktopProbe.java#L825) | — |
| REPLAY-03/S | Complete | Starting from live begins at zero | [DesktopChecks](../src/main/java/de/neitzel/nchess/DesktopChecks.java#L282) | — |
| REPLAY-03/R | Complete | Resuming preserves the selected position | [DesktopChecks](../src/main/java/de/neitzel/nchess/DesktopChecks.java#L425) | — |
| REPLAY-03/T | Complete | Each interval advances one ply | [sh scripts/desktop/run.sh intervals](../scripts/desktop/DesktopProbe.java#L857) | — |
| REPLAY-03/V | Complete | Changing speed replaces the delay without moving | [sh scripts/desktop/run.sh reschedule](../scripts/desktop/DesktopProbe.java#L886) | — |
| REPLAY-04/P | Complete | Pause holds position | [DesktopChecks](../src/main/java/de/neitzel/nchess/DesktopChecks.java#L348) | — |
| REPLAY-04/N | Complete | Manual navigation stops replay | [DesktopChecks](../src/main/java/de/neitzel/nchess/DesktopChecks.java#L362) | — |
| REPLAY-04/C | Complete | Replay and game clock pause independently | [DesktopChecks](../src/main/java/de/neitzel/nchess/DesktopChecks.java#L357) | — |
| REPLAY-04/D | Complete | New drawing stops replay | [sh scripts/desktop/run.sh drawing](../scripts/desktop/DesktopProbe.java#L950) | — |
| REPLAY-04/T | Complete | Leaving Notation stops replay | [sh scripts/desktop/run.sh leaveNotation](../scripts/desktop/DesktopProbe.java#L975) | — |
| REPLAY-04/M | Complete | Switch menus, resume only on dismissal and cancel on a command or changed review. | [DesktopProbe decisions](../scripts/desktop/DesktopProbe.java#L145) | — |
| REPLAY-05/V | Complete | Match the turn and side, including a bare number | [NavigationTest](../src/test/java/de/neitzel/nchess/NavigationTest.java#L30) | — |
| REPLAY-05/I | Complete | Invalid and absent targets preserve the position | [NavigationTest](../src/test/java/de/neitzel/nchess/NavigationTest.java#L30) | — |
| REPLAY-05/P | Complete | An invalid jump stops playback | [sh scripts/desktop/run.sh invalidJump](../scripts/desktop/DesktopProbe.java#L993) | — |
| REPLAY-06/A | Complete | Automatic end stops replay and follows live play | [sh scripts/desktop/run.sh automatic](../scripts/desktop/DesktopProbe.java#L1029) | — |
| REPLAY-06/M | Complete | Manual return stops replay and shows the live board | [sh scripts/desktop/run.sh manual](../scripts/desktop/DesktopProbe.java#L1050) | — |
| REPLAY-06/G | Complete | A completed game remains finished | [DesktopChecks](../src/main/java/de/neitzel/nchess/DesktopChecks.java#L297) | — |
| REPLAY-06/C | Complete | A paused clock stays paused | [sh scripts/desktop/run.sh clocks](../scripts/desktop/DesktopProbe.java#L1064) | — |

### Archive

[Store games and import an optional download](SPECIFICATION.md#archive) · [Code and checks](#archive-checks)

| Outcome | Status | Observable effect | Evidence | Scope or remaining check |
| --- | --- | --- | --- | --- |
| ARCH-01/A | Complete | The incomplete page adds no archive entry. An explicit fresh request can succeed. | [LichessImportTest](../src/test/java/de/neitzel/nchess/LichessImportTest.java#L109) | — |
| ARCH-02/A | Complete | The importer respects the requested deadline before retry. | [LichessImportTest](../src/test/java/de/neitzel/nchess/LichessImportTest.java#L93) | — |

### Pgn

[Exchange games and variations](SPECIFICATION.md#pgn) · [Code and checks](#pgn-checks)

| Outcome | Status | Observable effect | Evidence | Scope or remaining check |
| --- | --- | --- | --- | --- |
| PGN-01/A | Complete | The nested move and its comment survive the round trip. | [InterchangeTest](../src/test/java/de/neitzel/nchess/InterchangeTest.java#L29) | — |
| PGN-02/A | Complete | The later import result cannot overwrite the edit. | [sh scripts/desktop/run.sh lateImport](../scripts/desktop/DesktopProbe.java#L1215) | — |

### Position

[Set up a position](SPECIFICATION.md#position) · [Code and checks](#position-checks)

| Outcome | Status | Observable effect | Evidence | Scope or remaining check |
| --- | --- | --- | --- | --- |
| FEN-01/A | Complete | The invalid draft is rejected without replacing the open position. | [InterchangeTest](../src/test/java/de/neitzel/nchess/InterchangeTest.java#L54) | — |
| FEN-02/A | Complete | The clipboard describes the selected study position. | [sh scripts/desktop/run.sh fen](../scripts/desktop/DesktopProbe.java#L1154) | — |

### Study

[Edit a study and recover work](SPECIFICATION.md#study) · [Code and checks](#study-checks)

| Outcome | Status | Observable effect | Evidence | Scope or remaining check |
| --- | --- | --- | --- | --- |
| STUDY-01/A | Complete | The restored node retains its identity and annotations. | [StudyViewModelTest](../src/test/java/de/neitzel/nchess/StudyViewModelTest.java#L26) | — |
| STUDY-02/A | Complete | The original game keeps its moves and position. | [StudyViewModelTest](../src/test/java/de/neitzel/nchess/StudyViewModelTest.java#L65) | — |

### Analysis

[Interpret and retain a finding](SPECIFICATION.md#analysis) · [Code and checks](#analysis-checks)

| Outcome | Status | Observable effect | Evidence | Scope or remaining check |
| --- | --- | --- | --- | --- |
| EVAL-01/A | Complete | The late result is discarded. | [AnalysisViewModelTest](../src/test/java/de/neitzel/nchess/AnalysisViewModelTest.java#L36) | — |
| EVAL-02/A | Complete | Existing comments remain unchanged. | [AnalysisViewModelTest](../src/test/java/de/neitzel/nchess/AnalysisViewModelTest.java#L55) | — |

### Search

[Find a position across documents](SPECIFICATION.md#search) · [Code and checks](#search-checks)

| Outcome | Status | Observable effect | Evidence | Scope or remaining check |
| --- | --- | --- | --- | --- |
| FIND-01/A | Complete | The copy has a fresh identity independent of the source. | [sh scripts/desktop/run.sh identities](../scripts/desktop/DesktopProbe.java#L1301) | — |
| FIND-02/A | Complete | The dialog requests a fresh search on failed validation. | [sh scripts/desktop/run.sh staleHit](../scripts/desktop/DesktopProbe.java#L1332) | — |

### Personal-review

[Turn a completed game into personal questions](SPECIFICATION.md#personal-review) · [Code and checks](#personal-review-checks)

| Outcome | Status | Observable effect | Evidence | Scope or remaining check |
| --- | --- | --- | --- | --- |
| REVIEW-01/A | Complete | The finding records the mate without editing the study annotation. | [PersonalReviewTest](../src/test/java/de/neitzel/nchess/PersonalReviewTest.java#L33) | — |
| REVIEW-02/A | Complete | The operation fails without overwriting the unknown format. | [PersonalReviewTest](../src/test/java/de/neitzel/nchess/PersonalReviewTest.java#L34) | — |

### Openings

[Explore opening names and observations](SPECIFICATION.md#openings) · [Code and checks](#openings-checks)

| Outcome | Status | Observable effect | Evidence | Scope or remaining check |
| --- | --- | --- | --- | --- |
| BOOK-01/A | Complete | An earlier name is identified as such and its moves are not offered for the new position. | [LocalBookTest](../src/test/java/de/neitzel/nchess/LocalBookTest.java#L34) | — |
| BOOK-02/A | Complete | The failed update leaves the saved settings and current in-memory selection intact. | [LocalBookTest](../src/test/java/de/neitzel/nchess/LocalBookTest.java#L83) | — |

### Lesson-packages

[Exchange an original lesson](SPECIFICATION.md#lesson-packages) · [Code and checks](#lesson-packages-checks)

| Outcome | Status | Observable effect | Evidence | Scope or remaining check |
| --- | --- | --- | --- | --- |
| LESSON-01/A | Complete | The export contains the expected tasks without the private text and escapes worksheet markup. | [LessonPackageTest](../src/test/java/de/neitzel/nchess/LessonPackageTest.java#L40) | — |
| LESSON-02/A | Complete | Validation rejects the altered directory. | [LessonPackageTest](../src/test/java/de/neitzel/nchess/LessonPackageTest.java#L68) | — |

### Italian

[Practise the Italian Game](SPECIFICATION.md#italian) · [Code and checks](#italian-checks)

| Outcome | Status | Observable effect | Evidence | Scope or remaining check |
| --- | --- | --- | --- | --- |
| ITAL-01/A | Complete | The branches are legal and reach the expected nine endpoints. | [ItalianStudyTest](../src/test/java/de/neitzel/nchess/ItalianStudyTest.java#L68) | — |
| ITAL-02/A | Complete | The selected question, first attempt and hint count survive reopening. | [TrainingSessionTest](../src/test/java/de/neitzel/nchess/TrainingSessionTest.java#L59) | — |

### Tactics

[Review tactical exercises](SPECIFICATION.md#tactics) · [Code and checks](#tactics-checks)

| Outcome | Status | Observable effect | Evidence | Scope or remaining check |
| --- | --- | --- | --- | --- |
| TACT-01/A | Complete | It stays excluded after restart. Restoring it preserves the prior review state. | [ExerciseTest](../src/test/java/de/neitzel/nchess/ExerciseTest.java#L91) | — |
| TACT-02/A | Complete | Both mating choices are accepted for that card. | [ExerciseTest](../src/test/java/de/neitzel/nchess/ExerciseTest.java#L29) | — |

### Endings

[Check an endgame goal](SPECIFICATION.md#endings) · [Code and checks](#endings-checks)

| Outcome | Status | Observable effect | Evidence | Scope or remaining check |
| --- | --- | --- | --- | --- |
| END-01/A | Complete | Twelve exercises include both colors and checked mating continuations. | [EndingExerciseTest](../src/test/java/de/neitzel/nchess/EndingExerciseTest.java#L29) | — |
| END-02/A | Complete | The display distinguishes 99, 100 and 150 half-moves. | [EndingExerciseTest](../src/test/java/de/neitzel/nchess/EndingExerciseTest.java#L70) | — |

### About

[About NChess and platform menus](SPECIFICATION.md#about) · [Code and checks](#about-checks)

| Outcome | Status | Observable effect | Evidence | Scope or remaining check |
| --- | --- | --- | --- | --- |
| ABOUT-01/M | Partial | Menu placement | [check-menu.py · menu](../scripts/desktop/DesktopProbe.java#L228) | Native macOS system-menu and Windows window-menu selection still need desktop observations. |
| ABOUT-01/O | Complete | Invoking the Help item opens About | [DesktopChecks](../src/main/java/de/neitzel/nchess/DesktopChecks.java#L116) | — |
| ABOUT-02/V | Complete | Version visible in the window | [DesktopChecks](../src/main/java/de/neitzel/nchess/DesktopChecks.java#L142) | — |
| ABOUT-02/L | Complete | Author and project links | [sh scripts/desktop/run.sh overview](../scripts/desktop/DesktopProbe.java#L320) | — |
| ABOUT-02/T | Complete | Credits, licenses and system information are available | [DesktopChecks](../src/main/java/de/neitzel/nchess/DesktopChecks.java#L122) | — |
| ABOUT-03/L | Complete | Open and read locally without a network request | [sh scripts/desktop/run.sh offline](../scripts/desktop/DesktopProbe.java#L376) | — |
| ABOUT-03/E | Complete | Explicit project link requests the browser | [sh scripts/desktop/run.sh dispatch](../scripts/desktop/DesktopProbe.java#L392) | — |
| ABOUT-04/G | Complete | German contributions appear beside the correct credit | [sh scripts/desktop/run.sh german](../scripts/desktop/DesktopProbe.java#L480) | — |
| ABOUT-04/F | Complete | A local credit opens its first original | [sh scripts/desktop/run.sh firstOriginal](../scripts/desktop/DesktopProbe.java#L501) | — |
| ABOUT-04/S | Complete | Switch documents in a read-only viewer | [DesktopChecks](../src/main/java/de/neitzel/nchess/DesktopChecks.java#L135) | — |
| ABOUT-04/J | Complete | Available Java module notices can be selected | [sh scripts/desktop/notice.sh](../scripts/desktop/NoticeProbe.java#L53) | — |
| ABOUT-05/S | Complete | Summary shows generic external selection | [CreditsTest](../src/test/java/de/neitzel/nchess/CreditsTest.java#L43) | — |
| ABOUT-05/P | Complete | Private settings and game data stay out | [sh scripts/desktop/run.sh privacy](../scripts/desktop/DesktopProbe.java#L561) | — |
| ABOUT-05/C | Complete | Clipboard receives exactly the shareable report | [sh scripts/desktop/run.sh clipboard](../scripts/desktop/DesktopProbe.java#L591) | — |
| ABOUT-05/N | Complete | Copy sends nothing to support | [sh scripts/desktop/run.sh localCopy](../scripts/desktop/DesktopProbe.java#L615) | — |
| ABOUT-05/R | Complete | Refresh the reused window and the displayed report without exposing the private hint. | [DesktopProbe decisions](../scripts/desktop/DesktopProbe.java#L146) | — |
| ABOUT-06/S | Complete | German and English entries stay aligned | [sh scripts/desktop/run.sh bilingual](../scripts/desktop/DesktopProbe.java#L648) | — |
| ABOUT-06/D | Complete | Missing or stale credits are flagged | [python3 -I scripts/test-credit-drift.py](../scripts/test-credit-drift.py#L40) | — |

## Scope and observations

### Accepted behavior

A1, A2 and D2 are resolved in [the specification](SPECIFICATION.md#open-decisions).
The earlier observations led to the following regression checks.

On 22 December the `decisions` JavaFX scenario passed on macOS ARM64,
JDK 25 and headless JavaFX 27 using the development sources based on
e9a09c9. It exercises REPLAY-04, ABOUT-05 and TIME-03 with synthetic data.
This demonstrates window behavior separately from native menu placement.

### About limits of the checks

The original source checker alone accepted three synthetic changes. On macOS,
run `python3 -I scripts/test-credit-drift.py` after packaging. The independent
suite verifies the actual installed catalogue and checks disposable changes to
the filtered inventory, wrapper version and runtime paths. Review new files
and changed permissions separately.

- Inspect additional files under [the filtered resource root](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/pom.xml#L85-L93).
  The source inventory enumerates regular resources and licenses.
- Compare [the Maven Wrapper version](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/.mvn/wrapper/maven-wrapper.properties#L1)
  to the [catalogue](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/main/resources/de/neitzel/nchess/credits.tsv#L16).
  The Maven dependency check does not compare the wrapper property.
- Check every listed runtime path in the target image. A missing runtime
  reference can survive source validation after regenerating the notices.
  The [desktop check](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/main/java/de/neitzel/nchess/DesktopChecks.java#L131-L135) reads each listed text.

These cases describe detection limits. No missing third-party attribution
was established by these probes.

### Board verification
<!-- doc: id=board.checks kind=evidence audience=developer,reviewer -->

See [navigation tests](../src/test/java/de/neitzel/nchess/NavigationTest.java)
and [packaged UI checks](../src/main/java/de/neitzel/nchess/DesktopChecks.java).

### Menu interruption
<!-- doc: id=replay.menu kind=observation audience=reviewer,developer -->
<!-- relates: REPLAY-04 ABOUT-01 -->

Browsing suspends active replay. Dismissal resumes it after a full delay
only when the review remains unchanged. A command ends playback. Check
[the combined procedure](OPERATIONS.md#check-replay-and-about) and
[the desktop scenario](../scripts/desktop/DesktopProbe.java).

### Replay limits of the checks

On 19 December 2026, 57 JVM tests and the packaged desktop smoke check passed
on macOS ARM64. A temporary JavaFX probe exercised both menus, the About
window and independent clock and playback controls using a synthetic game.
It invoked controls programmatically at **0,5 s**. The longer interval in
the manual procedure allows time for a person to act.

In a second game the computer replied during a four-second delay. The
display stayed at the start. After switching to **0,5 s**, replay followed
both half-moves and stopped at the new current position.

The probe did not exercise the physical system menu or measure the accuracy
of each speed. There was no new Linux or Windows run. The committed tests
do not reproduce the entire combined procedure.

## Verification by rule

### Checkpoints checks

| Rule | Implementation | Evidence and limits |
| --- | --- | --- |
| SAVE-01 | [Paused restore](../src/main/java/de/neitzel/nchess/LocalGameSession.java#L99-L120) | [Timed round trip](../src/test/java/de/neitzel/nchess/GameCheckpointTest.java#L43-L67) restores both times after a simulated day. The test drives the model. |
| SAVE-02 | [Read and validate](../src/main/java/de/neitzel/nchess/GameCheckpoint.java#L91-L120) | [Damaged future and unknown schema](../src/test/java/de/neitzel/nchess/TakebackTest.java#L364-L379) exercise rejection. [opening](../scripts/desktop/DesktopProbe.java) (f98074d, Linux ARM64, Temurin 25.0.5.1+2, JavaFX 27.0.1.1, Xvfb, isolated network) · Unknown schema and an illegal move produced owned modal errors with diagnostics. Both preserved the paused game, cursor and clocks. Cancel and intact open passed with controlled chooser results. |
| SAVE-03 | [Write then move](../src/main/java/de/neitzel/nchess/GameCheckpoint.java#L72-L81) | [Unreplaceable target](../src/test/java/de/neitzel/nchess/TakebackTest.java#L380-L385) preserves the protected file. Other filesystems require separate checks. [saving](../scripts/desktop/DesktopProbe.java) (f98074d, Linux ARM64, Temurin 25.0.5.1+2, JavaFX 27.0.1.1, Xvfb, isolated network) · On Linux overlay storage an owned save error preserved the nonempty directory, sentinel and paused game. Cancellation and readable retry passed with controlled chooser results. |

On 19 December 2026 the NChess JVM suite passed all 57 tests on macOS.
The desktop picker and error dialogs were not exercised in this JVM run.

### Profile checks

| Rule | Code | Evidence and limits |
| --- | --- | --- |
| PROFILE-01 | [PracticePlan.java](../src/main/java/de/neitzel/nchess/PracticePlan.java) | [PracticePlanTest.java](../src/test/java/de/neitzel/nchess/PracticePlanTest.java#L35) · The controlled calendar checks the due date and stage reset. |
| PROFILE-02 | [PracticeFiles.java](../src/main/java/de/neitzel/nchess/PracticeFiles.java) | [PracticePlanTest.java](../src/test/java/de/neitzel/nchess/PracticePlanTest.java#L77) · The test compares the copied bytes and verifies the remaining files. |

### Archive checks

| Rule | Code | Evidence and limits |
| --- | --- | --- |
| ARCH-01 | [LichessImport.java](../src/main/java/de/neitzel/nchess/LichessImport.java) | [LichessImportTest.java](../src/test/java/de/neitzel/nchess/LichessImportTest.java#L110) · The test injects a truncated page and reopens the archive. |
| ARCH-02 | [LichessImport.java](../src/main/java/de/neitzel/nchess/LichessImport.java) | [LichessImportTest.java](../src/test/java/de/neitzel/nchess/LichessImportTest.java#L94) · A controlled response and clock exercise the wait offline. |

### PGN checks

| Rule | Code | Evidence and limits |
| --- | --- | --- |
| PGN-01 | [ArchiveActions.java](../src/main/java/de/neitzel/nchess/ArchiveActions.java#L162) | [InterchangeTest.java](../src/test/java/de/neitzel/nchess/InterchangeTest.java#L30) · The test compares parsed moves, annotations and formatted output. |
| PGN-02 | [ArchiveActions.java](../src/main/java/de/neitzel/nchess/ArchiveActions.java#L141) | Delay the read, edit a node, then finish the import and inspect the warning and selection. [lateImport](../scripts/desktop/DesktopProbe.java) (f98074d, Linux ARM64, Temurin 25.0.5.1+2, JavaFX 27.0.1.1, Xvfb, isolated network) · A latch held the import during a node annotation. The warning appeared without selection or replacement, and the edited tree and cursor survived. The clean control opened once. |

### Position checks

| Rule | Code | Evidence and limits |
| --- | --- | --- |
| FEN-01 | [PositionSetupDialog.java](../src/main/java/de/neitzel/nchess/PositionSetupDialog.java) | [InterchangeTest.java](../src/test/java/de/neitzel/nchess/InterchangeTest.java#L55) · The test checks a valid draft, invalid draft and unchanged model. |
| FEN-02 | [MainView.java](../src/main/java/de/neitzel/nchess/MainView.java#L378) | Copy from both tabs with different positions and compare the clipboard text. [fen](../scripts/desktop/DesktopProbe.java) (f98074d, Linux ARM64, Temurin 25.0.5.1+2, JavaFX 27.0.1.1, Xvfb, isolated network) · Three sentinel replacements matched all six FEN fields in study, live and study order. Board, node and score did not change. |

### Lesson-packages checks

| Rule | Code | Evidence and limits |
| --- | --- | --- |
| LESSON-01 | [LessonPackage.java](../src/main/java/de/neitzel/nchess/LessonPackage.java) | [LessonPackageTest.java](../src/test/java/de/neitzel/nchess/LessonPackageTest.java#L41) · The test compares the loaded package and worksheet content. |
| LESSON-02 | [LessonPackage.java](../src/main/java/de/neitzel/nchess/LessonPackage.java) | [LessonPackageTest.java](../src/test/java/de/neitzel/nchess/LessonPackageTest.java#L69) · The test changes metadata, PGN, worksheet and the file set. |

### Game checks

| Rule | Code | Evidence and limits |
| --- | --- | --- |
| GAME-01 | [LocalGameSession.java](../src/main/java/de/neitzel/nchess/LocalGameSession.java) | [LocalGameSessionTest.java](../src/test/java/de/neitzel/nchess/LocalGameSessionTest.java#L50) · The test checks the result and an attempted continuation. |
| GAME-02 | [GameViewModel.java](../src/main/java/de/neitzel/nchess/GameViewModel.java) | [LocalGameSessionTest.java](../src/test/java/de/neitzel/nchess/LocalGameSessionTest.java#L62) · The test checks the response status and the new move list. |

### Clock checks

| Rule | Code | Evidence and limits |
| --- | --- | --- |
| TIME-01 | [GameViewModel.java](../src/main/java/de/neitzel/nchess/GameViewModel.java#L195) | [GameCheckpointTest.java](../src/test/java/de/neitzel/nchess/GameCheckpointTest.java#L48) · The test uses a controlled clock and checks both balances. |
| TIME-02 | [LocalGameSession.java](../src/main/java/de/neitzel/nchess/LocalGameSession.java) | [GameCheckpointTest.java](../src/test/java/de/neitzel/nchess/GameCheckpointTest.java#L71) · The fixture compares a normal timeout with a bare opposing king. |
| TIME-03 | [AboutWindow](../src/main/java/de/neitzel/nchess/AboutWindow.java) | [decisions](../scripts/desktop/DesktopProbe.java) · The running clock lost time and showed a warning. The paused clock stayed unchanged. |

### Board checks

| Rule | Code | Evidence and limits |
| --- | --- | --- |
| BOARD-01 | [GameViewModel.java](../src/main/java/de/neitzel/nchess/GameViewModel.java#L163) | [GameViewModelTest.java](../src/test/java/de/neitzel/nchess/GameViewModelTest.java#L30) · The model test checks both orientation and identity. |
| BOARD-02 | [MainView.java](../src/main/java/de/neitzel/nchess/MainView.java#L191) | [DesktopChecks.java](../src/main/java/de/neitzel/nchess/DesktopChecks.java#L61) · The packaged desktop check drags f2 to f3 and reads the marking. |
| BOARD-03 | [MainView.java](../src/main/java/de/neitzel/nchess/MainView.java#L191) | Exercise both layers together and inspect the rendered board after Delete. [layers](../scripts/desktop/DesktopProbe.java) (f98074d, Linux ARM64, Temurin 25.0.5.1+2, JavaFX 27.0.1.1, Xvfb, isolated network) · Delete removed the ring and personal arrow. The rendered engine shaft and tip retained their endpoints and label, board and study node. |

### Takeback checks

| Rule | Code | Evidence and limits |
| --- | --- | --- |
| UNDO-01 | [TurnHistory.java](../src/main/java/de/neitzel/nchess/TurnHistory.java) | [TakebackTest.java](../src/test/java/de/neitzel/nchess/TakebackTest.java#L114) · The helper compares moves, active side, clock readings and position count. |
| UNDO-02 | [LocalGameSession.java](../src/main/java/de/neitzel/nchess/LocalGameSession.java) | [TakebackTest.java](../src/test/java/de/neitzel/nchess/TakebackTest.java#L135) · The test checks redo eligibility before and after the branch. |

### Replay checks

The [functional specification](SPECIFICATION.md#replay) and
historical links below refer to [7259761](https://github.com/kneitzel/NChess/tree/725976148c7b2646aae9b52fc538a1eb50baf4d6).

The desktop probes below cover the local 20 December candidate.

| Rule | Implementation | Evidence and scope |
| --- | --- | --- |
| REPLAY-01 | [Table selection](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/main/java/de/neitzel/nchess/NotationPane.java#L99-L114) and [arrows](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/main/java/de/neitzel/nchess/NotationPane.java#L181-L201) | [Desktop check](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/main/java/de/neitzel/nchess/DesktopChecks.java#L239-L251) selects both columns and the last move. The [arrow checks](../src/main/java/de/neitzel/nchess/DesktopChecks.java#L364-L365) step from ply one to two and zero. [startPosition](../scripts/desktop/DesktopProbe.java) (f98074d, Linux ARM64, Temurin 25.0.5.1+2, JavaFX 27.0.1.1, Xvfb, isolated network) · Anfang restored both the ordinary root and Black to move at move 42. The full line and live endpoint survived. [arrows](../scripts/desktop/DesktopProbe.java) (f98074d, Linux ARM64, Temurin 25.0.5.1+2, JavaFX 27.0.1.1, Xvfb, isolated network) · Back and Next visited 3 → 2 → 1 → 2 → 3 with matching boards, unchanged moves and the original live endpoint. |
| REPLAY-02 | [Read-only board](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/main/java/de/neitzel/nchess/GameViewModel.java#L502-L512) and [published state](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/main/java/de/neitzel/nchess/GameViewModel.java#L838-L854) | [Timed review](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/test/java/de/neitzel/nchess/GameViewModelTest.java#L41-L74) rejects a move and preserves the line. [Desktop check](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/main/java/de/neitzel/nchess/DesktopChecks.java#L292-L302) reviews during a pending search. The probe followed a new computer reply through to the end. [reply](../scripts/desktop/DesktopProbe.java) (f98074d, Linux ARM64, Temurin 25.0.5.1+2, JavaFX 27.0.1.1, Xvfb, isolated network) · The controlled UCI reply c7c5 followed e2e4 exactly once. Review stayed read-only at zero until Zur Partie displayed the new live position. |
| REPLAY-03 | [Playback loop](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/main/java/de/neitzel/nchess/GamePlayback.java#L41-L81) and [speed control](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/main/java/de/neitzel/nchess/NotationPane.java#L213-L229) | [Desktop check](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/main/java/de/neitzel/nchess/DesktopChecks.java#L260-L268) starts, changes speed and pauses. The [resume check](../src/main/java/de/neitzel/nchess/DesktopChecks.java#L423-L428) verifies the selected position at ply one before each navigation action. [empty](../scripts/desktop/DesktopProbe.java) (f98074d, Linux ARM64, Temurin 25.0.5.1+2, JavaFX 27.0.1.1, Xvfb, isolated network) · Playback was disabled before the first move and after reset. One move enabled playback at zero and the old deadline did not restart it. [intervals](../scripts/desktop/DesktopProbe.java) (f98074d, Linux ARM64, Temurin 25.0.5.1+2, JavaFX 27.0.1.1, Xvfb, isolated network) · All three 500 ms intervals produced one matching board and cursor transition each. The independent monotonic bounds were 450–850 ms per step. [reschedule](../scripts/desktop/DesktopProbe.java) (f98074d, Linux ARM64, Temurin 25.0.5.1+2, JavaFX 27.0.1.1, Xvfb, isolated network) · Changing from one to two seconds cancelled the old deadline. One step arrived 1950–2350 ms after selection and no duplicate followed during the next 1450 ms. |
| REPLAY-04 | [Pause](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/main/java/de/neitzel/nchess/GamePlayback.java#L54-L58) · [Seek](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/main/java/de/neitzel/nchess/GamePlayback.java#L83-L91) · [Interruption paths](DEVELOPMENT.md#interruptions) | [Start check](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/main/java/de/neitzel/nchess/DesktopChecks.java#L263-L268) checks the initial position immediately. The [local desktop check](../src/main/java/de/neitzel/nchess/DesktopChecks.java#L312-L360) also pauses after the first automatic move in a timed game. It checks ply one, the board after **1. e4** and **Abspielen** immediately and again after one second at **0,5 s** per move. [Return to game](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/main/java/de/neitzel/nchess/DesktopChecks.java#L278-L281) restarts replay and chooses **Zur Partie**. The button returns to **Abspielen**. The [four navigation cases](../src/main/java/de/neitzel/nchess/DesktopChecks.java#L363-L367) stay in review. [Assertions](../src/main/java/de/neitzel/nchess/DesktopChecks.java#L423-L450) observe **Abspielen** when the cursor changes, then check the target board, ply and button immediately and after a second. [Replay pause](../src/main/java/de/neitzel/nchess/DesktopChecks.java#L345-L360) leaves White losing time and Black unchanged. In a fresh game the [clock button](../src/main/java/de/neitzel/nchess/DesktopChecks.java#L369-L382) freezes both times while replay advances automatically from **1. e4** to **1... e5**. [Drawing check](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/main/java/de/neitzel/nchess/DesktopChecks.java#L273-L277) checks marks while already paused. The probe added a mark during playback and checked manual pause, navigation and tab changes. [drawing](../scripts/desktop/DesktopProbe.java) (f98074d, Linux ARM64, Temurin 25.0.5.1+2, JavaFX 27.0.1.1, Xvfb, isolated network) · A visible personal ring stopped active playback at ply one immediately and after 1100 ms. An uninterrupted control advanced. [leaveNotation](../scripts/desktop/DesktopProbe.java) (f98074d, Linux ARM64, Temurin 25.0.5.1+2, JavaFX 27.0.1.1, Xvfb, isolated network) · Switching from Notation stopped playback, preserved the hidden cursor across two intervals and restored the first board without resuming. The control advanced. |
| REPLAY-05 | [Target matching](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/main/java/de/neitzel/nchess/GameViewModel.java#L378-L394) | [Black start and invalid targets](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/test/java/de/neitzel/nchess/NavigationTest.java#L28-L53) · [Localized notation and unchanged PGN](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/test/java/de/neitzel/nchess/NavigationTest.java#L55-L83) [invalidJump](../scripts/desktop/DesktopProbe.java) (f98074d, Linux ARM64, Temurin 25.0.5.1+2, JavaFX 27.0.1.1, Xvfb, isolated network) · Malformed and out-of-range actions signalled invalid input and stopped playback without focus changes. Board, cursor and line held past the tick. A valid action reached ply two. |
| REPLAY-06 | [End detection](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/main/java/de/neitzel/nchess/GameViewModel.java#L357-L369) and [stop listener](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/main/java/de/neitzel/nchess/GamePlayback.java#L22-L30) | [Completed game and PGN](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/main/java/de/neitzel/nchess/DesktopChecks.java#L260-L282) · The probe reached the last move with the game clock paused. [automatic](../scripts/desktop/DesktopProbe.java) (f98074d, Linux ARM64, Temurin 25.0.5.1+2, JavaFX 27.0.1.1, Xvfb, isolated network) · The last tick returned to live once. After a further interval the next move extended the game and appeared immediately. [manual](../scripts/desktop/DesktopProbe.java) (f98074d, Linux ARM64, Temurin 25.0.5.1+2, JavaFX 27.0.1.1, Xvfb, isolated network) · Zur Partie restored the fourth board immediately. The score held across the cancelled tick and a fifth move extended the game. [clocks](../scripts/desktop/DesktopProbe.java) (f98074d, Linux ARM64, Temurin 25.0.5.1+2, JavaFX 27.0.1.1, Xvfb, isolated network) · The running clock lost time. Paused White and Black values stayed exact on automatic and manual return, immediately and after another 700 ms. |

### About checks

The 19 December baseline is supplemented by local checks through 22 December 2026. The [functional rules](SPECIFICATION.md#about)
give the expected outcomes. Follow the links for individual assertions.

| Rule and task | Code | Check and observed result | Remaining limit |
| --- | --- | --- | --- |
| [ABOUT-01 · Find Help](USER_GUIDE.md#open-and-close-the-window) | [Placement](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/main/java/de/neitzel/nchess/MainView.java#L277-L284) | [Startup assertion](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/main/java/de/neitzel/nchess/DesktopChecks.java#L97-L106) passed on macOS and Windows. [menu](../scripts/desktop/DesktopProbe.java) (f98074d, Linux ARM64, Temurin 25.0.5.1+2, JavaFX 27.0.1.1, Xvfb, isolated network) · The window menu contained Datei and Hilfe. Native pointer clicks on Hilfe and Über NChess opened the owned About window. | Native macOS system-menu and Windows window-menu selection still need desktop observations. |
| [ABOUT-02 · Identify the installation](USER_GUIDE.md#open-and-close-the-window) | [Window](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/main/java/de/neitzel/nchess/AboutWindow.java#L53-L81) and [overview](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/main/java/de/neitzel/nchess/AboutWindow.java#L87-L107) | [Startup check](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/main/java/de/neitzel/nchess/DesktopChecks.java#L106-L130) found four tabs and the version. A separate probe confirmed the owner and window reuse. [overview](../scripts/desktop/DesktopProbe.java) (f98074d, Linux ARM64, Temurin 25.0.5.1+2, JavaFX 27.0.1.1, Xvfb, isolated network) · The visible author and all three captions matched. Each link dispatched exactly its independently specified URL to a recorder. | The remote sites were not contacted. |
| [ABOUT-03 · Work offline](USER_GUIDE.md#read-a-license-offline) | [Local navigation](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/main/java/de/neitzel/nchess/AboutWindow.java#L216-L223) and [external action](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/main/java/de/neitzel/nchess/AboutWindow.java#L242-L252) | [Input checks](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/test/java/de/neitzel/nchess/CreditsTest.java#L54-L62) passed. The browser callback stayed idle on opening and local navigation. A simulated launch failure produced the expected message. [offline](../scripts/desktop/DesktopProbe.java) (f98074d, Linux ARM64, Temurin 25.0.5.1+2, JavaFX 27.0.1.1, Xvfb, isolated network) · The trace detected a blocked control and no other IP destination through shutdown. Both local keys and texts matched and no browser callback fired. [dispatch](../scripts/desktop/DesktopProbe.java) (f98074d, Linux ARM64, Temurin 25.0.5.1+2, JavaFX 27.0.1.1, Xvfb, isolated network) · Two explicit Webseite activations produced one matching request each. Local navigation and closure produced none. | The isolated Linux run observes connect and addressed send calls with strace. It does not qualify other platforms. |
| [ABOUT-04 · Read originals](USER_GUIDE.md#read-a-license-offline) | [Text lookup](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/main/java/de/neitzel/nchess/Credits.java#L147-L168) | [Document test](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/test/java/de/neitzel/nchess/CreditsTest.java#L19-L34) and [image checks](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/main/java/de/neitzel/nchess/DesktopChecks.java#L112-L138) passed. The missing-text probe recovered by selecting the application license. [german](../scripts/desktop/DesktopProbe.java) (f98074d, Linux ARM64, Temurin 25.0.5.1+2, JavaFX 27.0.1.1, Xvfb, isolated network) · Each German credit matched its group and adjacent contribution. Swapping descriptions and moving OpenJFX triggered the expected ID diagnostics. [firstOriginal](../scripts/desktop/DesktopProbe.java) (f98074d, Linux ARM64, Temurin 25.0.5.1+2, JavaFX 27.0.1.1, Xvfb, isolated network) · With the second OpenJFX text preselected, its credit opened the first key and the full read-only text matched the packaged original. [notice](../scripts/desktop/NoticeProbe.java) (f98074d, macOS 27.2.1 ARM64, NChess.app 1.0.1-SNAPSHOT, bundled Java 25.0.5.1) · In the installed selector, legal/java.base/aes.md replaced the previous text and matched the full read-only runtime file. | Other runtime builds require their own comparison. |
| [ABOUT-05 · Share a report](USER_GUIDE.md#share-system-information) | [Composition](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/main/java/de/neitzel/nchess/Credits.java#L175-L188) and [copy handler](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/main/java/de/neitzel/nchess/AboutWindow.java#L191-L207) | [Report checks](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/test/java/de/neitzel/nchess/CreditsTest.java#L40-L51) passed. The decisions scenario checked refresh in the existing window, the explicit button and exclusion of the private filename. [privacy](../scripts/desktop/DesktopProbe.java) (f98074d, Linux ARM64, Temurin 25.0.5.1+2, JavaFX 27.0.1.1, Xvfb, isolated network) · Both fresh dialogs showed the correct private hint and a generic external selection. No engine, option, player, event or study ID marker reached the report. [clipboard](../scripts/desktop/DesktopProbe.java) (f98074d, Linux ARM64, Temurin 25.0.5.1+2, JavaFX 27.0.1.1, Xvfb, isolated network) · Copy replaced a sentinel with the exact displayed report including line breaks, excluded the local label and button and displayed success. [localCopy](../scripts/desktop/DesktopProbe.java) (f98074d, Linux ARM64, Temurin 25.0.5.1+2, JavaFX 27.0.1.1, Xvfb, isolated network) · A fresh exact copy succeeded. The monitored process made only the blocked control connection and no browser request through shutdown. | Clipboard evidence is confined to a disposable X server. |
| [ABOUT-06 · Maintain credits](OPERATIONS.md#maintain-the-catalogue) | [Checker](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/scripts/check-nchess-rights#L281-L374) | The check and [four regression tests](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/scripts/test-credits.py#L24-L56) passed. [bilingual](../scripts/desktop/DesktopProbe.java) (f98074d, Linux ARM64, Temurin 25.0.5.1+2, JavaFX 27.0.1.1, Xvfb, isolated network) · All English rows and German group, URL and contribution mappings matched. The two Project entries use overview links and license captions. Omission, swap and stale-text controls identified language and credit. [drift](../scripts/test-credit-drift.py) (f98074d, macOS 27.2.1 ARM64, Python 3, packaged NChess.app) · The clean image matched the catalogue. Three fresh copies detected an extra filtered file, a stale wrapper credit and an absent runtime file after notice regeneration. | Run the independent suite alongside the source checker. |

The JVM suite had 57 passing tests on macOS ARM64 and Windows x64. The
macOS rerun verified the packaged application's class files against a
clean compilation. The Windows source tree matched the application sources.
The menu smoke check fires the About item directly. The separate macOS
probes exercised menu showing, dismissal, clock sampling, settings changes
and local failure handling. They are exploratory checks outside the committed
suite. The settings probe changed the model directly. It did not configure or
launch a real engine.

### Settings checks

| Rule | Code | Evidence and limits |
| --- | --- | --- |
| PREF-01 | [AppSettings.java](../src/main/java/de/neitzel/nchess/AppSettings.java) | [AppSettingsTest.java](../src/test/java/de/neitzel/nchess/AppSettingsTest.java#L37) · The fixture checks the missing file and its later presence. |
| PREF-02 | [GameViewModel.java](../src/main/java/de/neitzel/nchess/GameViewModel.java#L124) | [AppSettingsTest.java](../src/test/java/de/neitzel/nchess/AppSettingsTest.java#L55) · The test checks stale and applied outcomes separately. |

### Study checks

| Rule | Code | Evidence and limits |
| --- | --- | --- |
| STUDY-01 | [StudyViewModel.java](../src/main/java/de/neitzel/nchess/StudyViewModel.java) | [StudyViewModelTest.java](../src/test/java/de/neitzel/nchess/StudyViewModelTest.java#L27) · The regression checks parent, child, selection and comments. |
| STUDY-02 | [StudyPane.java](../src/main/java/de/neitzel/nchess/StudyPane.java#L148) | [StudyViewModelTest.java](../src/test/java/de/neitzel/nchess/StudyViewModelTest.java#L66) · The live model is inspected after editing the copy. |

### Analysis checks

| Rule | Code | Evidence and limits |
| --- | --- | --- |
| EVAL-01 | [AnalysisViewModel.java](../src/main/java/de/neitzel/nchess/AnalysisViewModel.java#L333) | [AnalysisViewModelTest.java](../src/test/java/de/neitzel/nchess/AnalysisViewModelTest.java#L37) · The test checks the selected node and absence of an obsolete finding. |
| EVAL-02 | [AnalysisViewModel.java](../src/main/java/de/neitzel/nchess/AnalysisViewModel.java#L190) | [AnalysisViewModelTest.java](../src/test/java/de/neitzel/nchess/AnalysisViewModelTest.java#L56) · The test compares annotations before and after storing evidence. |

### Search checks

| Rule | Code | Evidence and limits |
| --- | --- | --- |
| FIND-01 | [SearchDialog.java](../src/main/java/de/neitzel/nchess/SearchDialog.java#L161) | Open one reference twice and compare the document IDs and original bytes. [identities](../scripts/desktop/DesktopProbe.java) (f98074d, Linux ARM64, Temurin 25.0.5.1+2, JavaFX 27.0.1.1, Xvfb, isolated network) · Two opens in each external category returned distinct IDs at the matched node. Local edits did not leak and source bytes and ID stayed unchanged. Only the native directory chooser was substituted. |
| FIND-02 | [SearchDialog.java](../src/main/java/de/neitzel/nchess/SearchDialog.java#L168) | Change a disposable matched document before opening the hit and verify that no stale tree replaces the study. [staleHit](../scripts/desktop/DesktopProbe.java) (f98074d, Linux ARM64, Temurin 25.0.5.1+2, JavaFX 27.0.1.1, Xvfb, isolated network) · Replacing a matched document produced the exact stale-hit warning and preserved the pending study. A fresh query returned zero hits, then restoring the original permitted a successful open. |

### Personal-review checks

| Rule | Code | Evidence and limits |
| --- | --- | --- |
| REVIEW-01 | [PersonalReview.java](../src/main/java/de/neitzel/nchess/PersonalReview.java) | [PersonalReviewTest.java](../src/test/java/de/neitzel/nchess/PersonalReviewTest.java#L53) · The test checks the evidence and original comment. |
| REVIEW-02 | [PersonalReview.java](../src/main/java/de/neitzel/nchess/PersonalReview.java) | [PersonalReviewTest.java](../src/test/java/de/neitzel/nchess/PersonalReviewTest.java#L64) · The fixture checks the original text after refusal. |

### Openings checks

| Rule | Code | Evidence and limits |
| --- | --- | --- |
| BOOK-01 | [KnowledgePane.java](../src/main/java/de/neitzel/nchess/KnowledgePane.java) | [LocalBookTest.java](../src/test/java/de/neitzel/nchess/LocalBookTest.java#L35) · The test checks the label and empty candidate list. |
| BOOK-02 | [LocalBook.java](../src/main/java/de/neitzel/nchess/LocalBook.java) | [LocalBookTest.java](../src/test/java/de/neitzel/nchess/LocalBookTest.java#L84) · The test compares settings bytes and the original active object. |

### Italian checks

| Rule | Code | Evidence and limits |
| --- | --- | --- |
| ITAL-01 | [StudyKnowledge.java](../src/main/java/de/neitzel/nchess/StudyKnowledge.java) | [ItalianStudyTest.java](../src/test/java/de/neitzel/nchess/ItalianStudyTest.java#L69) · The traversal checks legal moves, terminal positions and shared junctions. |
| ITAL-02 | [TrainingSession.java](../src/main/java/de/neitzel/nchess/TrainingSession.java) | [TrainingSessionTest.java](../src/test/java/de/neitzel/nchess/TrainingSessionTest.java#L60) · The test reopens the progress file and compares the stored state. |

### Tactics checks

| Rule | Code | Evidence and limits |
| --- | --- | --- |
| TACT-01 | [TrainingSession.java](../src/main/java/de/neitzel/nchess/TrainingSession.java) | [ExerciseTest.java](../src/test/java/de/neitzel/nchess/ExerciseTest.java#L92) · The test rebuilds the session and compares exclusion and review flags. |
| TACT-02 | [Exercise.java](../src/main/java/de/neitzel/nchess/Exercise.java) | [ExerciseTest.java](../src/test/java/de/neitzel/nchess/ExerciseTest.java#L53) · The test checks the number of choices and evaluates mating moves. |

### Endings checks

| Rule | Code | Evidence and limits |
| --- | --- | --- |
| END-01 | [Exercise.java](../src/main/java/de/neitzel/nchess/Exercise.java) | [EndingExerciseTest.java](../src/test/java/de/neitzel/nchess/EndingExerciseTest.java#L30) · The test counts the entries and checks the legal replies after mating moves. |
| END-02 | [TrainerPane.java](../src/main/java/de/neitzel/nchess/TrainerPane.java) | [EndingExerciseTest.java](../src/test/java/de/neitzel/nchess/EndingExerciseTest.java#L71) · The test compares the claim and end messages. |

### Desktop checks

| Rule | Code | Evidence and limits |
| --- | --- | --- |
| APP-01 | [NChess.java](../src/main/java/de/neitzel/nchess/NChess.java) | [DesktopChecks.java](../src/main/java/de/neitzel/nchess/DesktopChecks.java#L54) · The local image passed the macOS relocation and smoke check. |
| APP-02 | [pom.xml](../pom.xml) | [DesktopChecks.java](../src/main/java/de/neitzel/nchess/DesktopChecks.java#L54) · [Windows image run](https://github.com/kneitzel/nchess-windows-ci/actions/runs/50617385800) · [packaged launch](../src/main/java/de/neitzel/nchess/DesktopChecks.java) (f98074d, Linux and macOS ARM64, Windows Server 2025 x64, bundled Java 25.0.5.1) · The matching launchers passed offline game, board, study and resource checks on all three platforms. |

## Remaining checks

| Outcome | Kind | Functional | Environment | Evidence | Steps | Acceptance | Automation | Release |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| ABOUT-01/M | PLATFORM_TEST | Complete | macOS ARM64 and Windows x64, rerun Linux on the candidate | Linux ARM64 window menu opened About | [Run the menu check](OPERATIONS.md#check-an-installation) | Datei and Hilfe in the system bar on Mac or within the window elsewhere, native Help opens owned About | automated | review |
