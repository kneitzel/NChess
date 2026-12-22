# Operations and troubleshooting

[All handbooks](README.md) · [Specification](SPECIFICATION.md) · [Verification](VERIFICATION.md)

Start with installation and configuration. Use disposable files for recovery tests and keep private games and learning profiles out of support reports.

## Contents

1. [Check the desktop installation](#check-the-desktop-installation)
2. [Configure an engine and notation](#configure-an-engine-and-notation)
3. [Schedule reviews and protect progress](#schedule-reviews-and-protect-progress)
4. [Start and finish a game](#start-and-finish-a-game)
5. [Move, rotate and mark the board](#move-rotate-and-mark-the-board)
6. [Read and pause a game clock](#read-and-pause-a-game-clock)
7. [Return to an earlier decision](#return-to-an-earlier-decision)
8. [Rehearse recovery](#rehearse-recovery)
9. [Check replay and About](#check-replay-and-about)
10. [Troubleshooting replay](#troubleshooting-replay)
11. [Store games and import an optional download](#store-games-and-import-an-optional-download)
12. [Exchange games and variations](#exchange-games-and-variations)
13. [Set up a position](#set-up-a-position)
14. [Edit a study and recover work](#edit-a-study-and-recover-work)
15. [Interpret and retain a finding](#interpret-and-retain-a-finding)
16. [Find a position across documents](#find-a-position-across-documents)
17. [Turn a completed game into personal questions](#turn-a-completed-game-into-personal-questions)
18. [Explore opening names and observations](#explore-opening-names-and-observations)
19. [Exchange an original lesson](#exchange-an-original-lesson)
20. [Practise the Italian Game](#practise-the-italian-game)
21. [Review tactical exercises](#review-tactical-exercises)
22. [Check an endgame goal](#check-an-endgame-goal)
23. [Troubleshooting About NChess](#troubleshooting-about-nchess)
24. [Diagnose the installed package](#diagnose-the-installed-package)
25. [Recover from a missing text](#recover-from-a-missing-text)

## Check the desktop installation
<!-- doc: id=desktop.run kind=troubleshooting audience=operator -->
<!-- relates: APP-01 APP-02 -->

Follow the [platform-specific build and smoke instructions](../README.md#build-and-launch). Preserve the launch log, platform and image identity. A JVM run cannot attest to packaged resources. On macOS use a fresh output directory for each relocation check.

## Configure an engine and notation
<!-- doc: id=settings.run kind=troubleshooting audience=operator -->
<!-- relates: PREF-01 PREF-02 -->

After restart check the executable and local book separately. Diagnose a missing external binary before changing the search limits. Compare the same legal move in the visible notation and exported text.

## Schedule reviews and protect progress
<!-- doc: id=profile.run kind=troubleshooting audience=operator -->
<!-- relates: PROFILE-01 PROFILE-02 -->

Close the application before restoration. Preserve the current data, restore only the matching profile files to the active data directory, then check due items and suspended cards. See [backup and schedule](USER_GUIDE.md#review-dates-and-privacy).

## Start and finish a game
<!-- doc: id=game.run kind=troubleshooting audience=operator -->
<!-- relates: GAME-01 GAME-02 -->

For a short local check use two human players and play 1. f3 e5 2. g4 Qh4#. Expect checkmate, a final black move in notation and a locked board. If resignation is unavailable, check the selected tab, replay cursor and result.

## Move, rotate and mark the board
<!-- doc: id=board.run kind=troubleshooting audience=operator -->
<!-- relates: BOARD-01 BOARD-02 BOARD-03 -->

Compare board input with the move list. If the board refuses input, check for a completed game, replay position, paused clock or computer turn. Test keyboard interaction with focus on the board. Verify the last move after rotating.

## Read and pause a game clock
<!-- doc: id=clock.run kind=troubleshooting audience=operator -->
<!-- relates: TIME-01 TIME-02 -->

To reproduce a clock issue record the time control, active side, board mode and both readings before and after the action. Compare a rejected move with a legal one. Keep elapsed time and increment separate when interpreting a checkpoint.

## Return to an earlier decision
<!-- doc: id=takeback.run kind=troubleshooting audience=operator -->
<!-- relates: UNDO-01 UNDO-02 -->

If the opponent appears to move twice, compare the move list at the boundary, the pending search and the active clock. Preserve a checkpoint before changing branches. Compare a fresh turn with an undo while the computer is still thinking.

## Rehearse recovery
<!-- doc: id=checkpoints.recovery kind=troubleshooting audience=operator,player -->
<!-- relates: SAVE-01 SAVE-02 SAVE-03 -->

Use a disposable game and a fresh directory. Record the position and both
times before reopening. Check that the restored game waits for **Fortsetzen**.
Preserve the previous good file when testing a failed save. A target folder
must allow temporary files and the requested replacement operation.
If a checkpoint cannot be read, keep the original bytes and use a known
good copy. Do not edit the schema to bypass validation.

## Check replay and About
<!-- doc: id=replay.menu-check kind=procedure audience=operator,reviewer -->
<!-- relates: REPLAY-03 REPLAY-04 REPLAY-05 REPLAY-06 ABOUT-01 -->

Use a disposable local game in **1.0.1-SNAPSHOT**. Keep any existing game
safe before starting another. No account, external engine or network access
is needed. Use two local players, five minutes each and no increment.

1. Play `1. e4 e5 2. Nf3 Nc6`. In **Notation**, choose **0,5 s** and
   **Abspielen**. Check **Rückblick · Anfang** and advancing positions.
   Choose **Pause** before the end. The display should hold its position.
2. Enter `1...`. Try `9...`. The second jump should fail and leave the
   board after Black's first move. Check that the button reads **Abspielen**.
3. Choose **4 s** to leave time for manual interaction. Resume and immediately
   open **Datei**, then dismiss it. Repeat from `1...` with **Hilfe**.
   The position must hold during browsing. After dismissal the next step
   waits a full interval. Switching menus must not advance the replay.
4. Repeat with **Hilfe → Über NChess**. White's clock keeps running and
   About shows a warning. Closing About leaves replay stopped. With the
   clock paused, repeat the check and verify both balances stay fixed.
5. From `1...` resume playback at **4 s** and choose **Uhr pausieren**.
   Confirm **Aktuelle Stellung** after the remaining two steps and check
   that **Fortsetzen** is still offered. Verify the four moves remain.

For a manual check, allow for the time it takes to operate the controls.
Repeat with a longer interval if playback ended before the action.
Use [the installation checks](#check-an-installation)
if the expected menu or window is missing.

## Troubleshooting replay
<!-- doc: id=replay.troubleshooting kind=troubleshooting audience=player,operator -->
<!-- relates: REPLAY-02 REPLAY-03 REPLAY-04 REPLAY-05 -->

| Symptom | Check and recovery |
| --- | --- |
| **Abspielen** is disabled | Check that the local game has a move and **Notation** is selected. An analysis variation has a separate move history. |
| A move is rejected on the board | Check for **Rückblick**. Use **Zur Partie**, then check the turn, result and clock. [Practise separately](USER_GUIDE.md#reviewing-and-practising-a-game) to try a different line. |
| **Zug nicht gefunden** | Check the side, turn number and punctuation against [the jump examples](USER_GUIDE.md#jump-to-a-move). A game may start with Black. |
| Replay stopped unexpectedly | Check for a menu command, manual navigation, a drawing or a tab change. [Resume from the displayed move](USER_GUIDE.md#resume-after-opening-a-menu). |
| Time is running during review | [Check the game clock](USER_GUIDE.md#inspect-a-position). The replay delay has no effect on a player's time allowance. |
| The clock stays paused after visiting **Analyse** | Return to **Notation** and use **Fortsetzen** when ready. |

If a mismatch persists, record the version, platform, starting side and
turn number, speed, selected position, control labels and exact actions.
Reproduce with a short synthetic game before sharing any details.

## Store games and import an optional download
<!-- doc: id=archive.run kind=troubleshooting audience=operator -->
<!-- relates: ARCH-01 ARCH-02 -->

On rate limiting respect the displayed wait. For an oversized interval narrow the selection. After an interrupted page check the archive before retrying. Do not copy private archives into shared lesson packages.

## Exchange games and variations
<!-- doc: id=pgn.run kind=troubleshooting audience=operator -->
<!-- relates: PGN-01 PGN-02 -->

Reopen an exported copy before sharing. Check tags, comments, nested variations and rights to the material. If the analysis changed during import save the current study and restart the import.

## Set up a position
<!-- doc: id=position.run kind=troubleshooting audience=operator -->
<!-- relates: FEN-01 FEN-02 -->

Round-trip a known position with Black to move. Compare all six FEN fields and then make one legal move. If validation fails retain the current game and correct the draft. For an exact timed continuation use a checkpoint.

## Edit a study and recover work
<!-- doc: id=study.run kind=troubleshooting audience=operator -->
<!-- relates: STUDY-01 STUDY-02 -->

Before recovery preserve the current file. Distinguish an older automatic snapshot from a deliberately saved version by inspecting the branch, cursor and annotations. A recovery file is a single fallback, so keep separate copies for milestones.

## Interpret and retain a finding
<!-- doc: id=analysis.run kind=troubleshooting audience=operator -->
<!-- relates: EVAL-01 EVAL-02 -->

If results vanish, check whether you moved to another node or changed engine. Reproduce with the built-in engine and a fixed position. Compare equivalent search conditions before interpreting score loss.

## Find a position across documents
<!-- doc: id=search.run kind=troubleshooting audience=operator -->
<!-- relates: FIND-01 FIND-02 -->

Use a small disposable collection to compare direct and indexed results. Remove a source and rerun. If a hit became stale refresh the search. Clear the appropriate private index when removing originals. Recovery documents and backups require separate handling.

## Turn a completed game into personal questions
<!-- doc: id=personal-review.run kind=troubleshooting audience=operator -->
<!-- relates: REVIEW-01 REVIEW-02 -->

On a read error retain the current `personal.tasks` file. Back up the entire profile before attempting recovery. A stored result tag is a declaration, so establish separately that a game has ended.

## Explore opening names and observations
<!-- doc: id=openings.run kind=troubleshooting audience=operator -->
<!-- relates: BOOK-01 BOOK-02 -->

If the displayed source has reverted to the teaching sample, check availability and the recorded digest before replacing the selection. A changed file at the same path requires a deliberate update. Preserve a working copy until the new selection is verified.

## Exchange an original lesson
<!-- doc: id=lesson-packages.run kind=troubleshooting audience=operator -->
<!-- relates: LESSON-01 LESSON-02 -->

When a copy fails validation compare it with the original export, including line endings and unexpected files. Restore all three files from a known good copy. Keep personal progress and other material out of this directory.

## Practise the Italian Game
<!-- doc: id=italian.run kind=troubleshooting audience=operator -->
<!-- relates: ITAL-01 ITAL-02 -->

On reopening inspect the side and current decision. A free-play continuation is temporary. Preserve `italian.progress` before testing migration. If validation fails restore matching lesson assets from the corresponding build.

## Review tactical exercises
<!-- doc: id=tactics.run kind=troubleshooting audience=operator -->
<!-- relates: TACT-01 TACT-02 -->

If a question is missing, clear filters and check suspension before touching `tactics.progress`. For a disputed mate reproduce the position, side to move and every legal defense.

## Check an endgame goal
<!-- doc: id=endings.run kind=troubleshooting audience=operator -->
<!-- relates: END-01 END-02 -->

When no table result is available, retain the exercise and inspect the configured tool and data paths. Record the exact FEN and side. Do not extrapolate a reviewed rook ending to a nearby position.

## Troubleshooting About NChess
<!-- doc: id=about.troubleshooting kind=troubleshooting audience=player,operator -->

| Symptom | Action |
| --- | --- |
| Missing **Hilfe** or **Datei** | Activate the main window and check the macOS screen menu or the Windows/Linux window menu. Confirm the running package. Version 1.0.0 predates About. |
| **Die Projektinformationen konnten nicht geladen werden.** | Record the error and the version of the installed package. Ask the person maintaining the installation to check the package. |
| **Der ausgewählte Text ist in dieser Installation nicht verfügbar.** | Follow the [local license checks](USER_GUIDE.md#read-a-license-offline). For repairs, ask the maintainer to follow “Recover from a missing text” in the Operations manual. |
| **Der Browser konnte nicht geöffnet werden.** | Check the default browser and desktop policy. Local texts remain accessible. A remote page failure after browser launch may appear only in the browser. |
| **Kopieren nicht möglich** | Check access to the desktop clipboard. Retry with a private draft. Never assume a previous clipboard value is the current report. |
| Unexpected engine information | Choose **Aktualisieren** in **Systeminformationen**. Check the selected analysis engine separately from the built-in opponent. Selection alone does not establish that the engine works. |
| **Eröffnungsverzeichnis · nicht verfügbar** | This message concerns the opening dictionary. Record the version and ask the maintainer to check the installation. Changing the engine will not restore the dictionary. |

## Diagnose the installed package
<!-- doc: id=about.diagnose kind=procedure audience=operator -->

If About failed to open with an I/O error, check the build version resource,
catalogue and readable runtime notices. Restore a complete matching
installation if necessary. For an unavailable opening dictionary, inspect
the bundled resource and [its build instructions](DEVELOPMENT.md#reproducing-the-dictionary).
For a missing document, [isolate the affected text](#recover-from-a-missing-text).

## Recover from a missing text
<!-- doc: id=about.recovery kind=procedure audience=operator -->

1. Review the [player's local license checks](USER_GUIDE.md#read-a-license-offline)
   and identify the affected package.
2. Determine the source using the [document lookup rules](DEVELOPMENT.md#catalogue-and-local-documents).
   Check runtime notices in the **running** Java installation. A desktop
   image has its own runtime. Other originals come from the application JAR.
3. For a development image, rebuild using the designated Temurin JDK.
   A Homebrew JDK used in testing lacked `legal/java.desktop/freetype.md`.
   For an installed image, restore the complete matching package from a
   trusted source. Keep the corresponding notices and source archives with it.
   Do not substitute files from a different version.
4. Repeat the failed selection and the local software-license check.
   Escalate a remaining mismatch with the recorded version and document name.
   A readable substitute cannot verify the missing original.

About has no independent service, backup, migration or uninstall step.
Before replacing an application, save open work and preserve the configured
[application data directory](../README.md). Never clear a player's data
to repair a bundled text. Rollback restores the prior feature set. Version
1.0.0 cannot be used to verify this window. Full reinstall and rollback
were not exercised in this documentation check.

## Appendix

1. [Sources accompanying desktop packages](../README.md#sources-accompanying-desktop-packages)

## Installation and maintenance

### Check an installation
<!-- manual: ABOUT-01/M -->

After packaging, use `python3 scripts/desktop/check-menu.py --disposable-desktop`
on a reserved graphical desktop on each platform. The check takes control
of menus. On macOS allow the test account to use accessibility and System
Events. Record revision, OS, desktop and both scenario results. If the
native check fails, keep the platform pending and inspect it as follows.

For ABOUT-01/M select Help with the native menu on the target system.
Check the macOS system menu or the Windows or Linux window menu with
the main window active. Record the platform and whether About opened.
An action fired by code alone cannot establish menu placement.

Use the main window of **1.0.1-SNAPSHOT** at the [documented revision](https://github.com/kneitzel/NChess/tree/725976148c7b2646aae9b52fc538a1eb50baf4d6).
No account, engine, administrator rights or network connection is required to
read the local documents. Use an ordinary desktop session. A build from source
may need repository access to fetch dependencies.

1. With no timed game in progress, open **Hilfe → Über NChess**. Check the
   version and all four tabs. Confirm the menu placement with the
   [platform guide](USER_GUIDE.md#open-and-close-the-window).
2. In **Danksagungen**, follow **CC0 1.0**, then switch to the software
   license and a Java module notice under **Lizenzen**. Each selection
   should show readable text without starting a browser.
3. Compare **Systeminformationen** with the installation. For a clipboard
   check, use a test desktop with synthetic settings and a disposable
   clipboard. Paste locally and compare with the displayed summary. Confirm
   that the separate local engine label is absent.
4. Change settings and invoke About again. Check the same tab, the refreshed summary and the **Aktualisieren** button.

To check the effect of opening the window during a timed game, follow
[Check replay and About](#check-replay-and-about).

### Maintain the catalogue

Follow [Maintaining credits](../RIGHTS.md#maintaining-credits) for the
source of truth, regeneration command and manual review. Work in a trusted
NChess checkout. Inspect the diff of the catalogue and generated English
tables together. Preserve handwritten notices. Website acknowledgements need
separate review.

From the project root, run the read-only catalogue checks with Python 3.

```sh
python3 -I scripts/check-nchess-rights credits
python3 -I scripts/test-credits.py
```

For Java and image checks use the [project build and platform instructions](../README.md#build-and-launch).
The development baseline uses JDK 25, JavaFX 27.0.1.1 and NeitzelLib
1.0.12. Desktop acceptance uses Temurin 25.0.5.1+2. The commands below
show the macOS path with dependencies available and a graphical session.

```sh
./mvnw test
./mvnw clean verify javadoc:test-javadoc
./target/app/NChess.app/Contents/MacOS/NChess --smoke-test
```

Expect a zero exit and **NChess offline check passed** from the launcher.
For delivery, check a relocated image and its matching sources separately.
The development checks do not authorize a release.
