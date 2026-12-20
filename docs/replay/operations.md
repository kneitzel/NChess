# Checking and troubleshooting game replay

[Replay home](README.md) · [Operations manual contents](../README.md#operations-manual) · [Verification contents](../README.md#verification) · [Player guide](guide.md)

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
   Record the position and button before and after each dismissal.
4. Repeat with **Hilfe → Über NChess**. Observe White's clock, close About
   and check whether replay resumes. Compare with [the A2 observation](README.md#menu-interruption).
   The desired menu behavior remains undecided.
5. From `1...` resume playback at **4 s** and choose **Uhr pausieren**.
   Confirm **Aktuelle Stellung** after the remaining two steps and check
   that **Fortsetzen** is still offered. Verify the four moves remain.

For a manual check, allow for the time it takes to operate the controls.
Repeat with a longer interval if playback ended before the action.
Use [the installation checks](../about/operations.md#check-an-installation)
if the expected menu or window is missing.

## Troubleshooting
<!-- doc: id=replay.troubleshooting kind=troubleshooting audience=player,operator -->
<!-- relates: REPLAY-02 REPLAY-03 REPLAY-04 REPLAY-05 -->

| Symptom | Check and recovery |
| --- | --- |
| **Abspielen** is disabled | Check that the local game has a move and **Notation** is selected. An analysis variation has a separate move history. |
| A move is rejected on the board | Check for **Rückblick**. Use **Zur Partie**, then check the turn, result and clock. [Practise separately](../../README.md#reviewing-and-practising-a-game) to try a different line. |
| **Zug nicht gefunden** | Check the side, turn number and punctuation against [the jump examples](guide.md#jump-to-a-move). A game may start with Black. |
| Replay stopped unexpectedly | Check for a menu, manual navigation, a drawing or a tab change. [Resume from the displayed move](guide.md#resume-after-opening-a-menu). |
| Time is running during review | [Check the game clock](guide.md#inspect-a-position). The replay delay has no effect on a player's time allowance. |
| The clock stays paused after visiting **Analyse** | Return to **Notation** and use **Fortsetzen** when ready. |

If a mismatch persists, record the version, platform, starting side and
turn number, speed, selected position, control labels and exact actions.
Reproduce with a short synthetic game before sharing any details.

## Verification by rule

The [functional specification](README.md#functional-specification) and
historical links below refer to [7259761](https://github.com/kneitzel/NChess/tree/725976148c7b2646aae9b52fc538a1eb50baf4d6).

The desktop probes below cover the local 20 December candidate.

| Rule | Implementation | Evidence and scope |
| --- | --- | --- |
| REPLAY-01 | [Table selection](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/main/java/de/neitzel/nchess/NotationPane.java#L99-L114) and [arrows](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/main/java/de/neitzel/nchess/NotationPane.java#L181-L201) | [Desktop check](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/main/java/de/neitzel/nchess/DesktopChecks.java#L239-L251) selects both columns and the last move. The [arrow checks](../../src/main/java/de/neitzel/nchess/DesktopChecks.java#L344-L345) step from ply one to two and zero. [startPosition](../../scripts/desktop/DesktopProbe.java) (f98074d, Linux ARM64, Temurin 25.0.5.1+2, JavaFX 27.0.1.1, Xvfb, isolated network) · Anfang restored both the ordinary root and Black to move at move 42. The full line and live endpoint survived. [arrows](../../scripts/desktop/DesktopProbe.java) (f98074d, Linux ARM64, Temurin 25.0.5.1+2, JavaFX 27.0.1.1, Xvfb, isolated network) · Back and Next visited 3 → 2 → 1 → 2 → 3 with matching boards, unchanged moves and the original live endpoint. |
| REPLAY-02 | [Read-only board](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/main/java/de/neitzel/nchess/GameViewModel.java#L502-L512) and [published state](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/main/java/de/neitzel/nchess/GameViewModel.java#L838-L854) | [Timed review](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/test/java/de/neitzel/nchess/GameViewModelTest.java#L41-L74) rejects a move and preserves the line. [Desktop check](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/main/java/de/neitzel/nchess/DesktopChecks.java#L292-L302) reviews during a pending search. The probe followed a new computer reply through to the end. [reply](../../scripts/desktop/DesktopProbe.java) (f98074d, Linux ARM64, Temurin 25.0.5.1+2, JavaFX 27.0.1.1, Xvfb, isolated network) · The controlled UCI reply c7c5 followed e2e4 exactly once. Review stayed read-only at zero until Zur Partie displayed the new live position. |
| REPLAY-03 | [Playback loop](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/main/java/de/neitzel/nchess/GamePlayback.java#L41-L81) and [speed control](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/main/java/de/neitzel/nchess/NotationPane.java#L213-L229) | [Desktop check](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/main/java/de/neitzel/nchess/DesktopChecks.java#L260-L268) starts, changes speed and pauses. The [resume check](../../src/main/java/de/neitzel/nchess/DesktopChecks.java#L402-L406) verifies the selected position at ply one before each navigation action. [empty](../../scripts/desktop/DesktopProbe.java) (f98074d, Linux ARM64, Temurin 25.0.5.1+2, JavaFX 27.0.1.1, Xvfb, isolated network) · Playback was disabled before the first move and after reset. One move enabled playback at zero and the old deadline did not restart it. [intervals](../../scripts/desktop/DesktopProbe.java) (f98074d, Linux ARM64, Temurin 25.0.5.1+2, JavaFX 27.0.1.1, Xvfb, isolated network) · All three 500 ms intervals produced one matching board and cursor transition each. The independent monotonic bounds were 450–850 ms per step. [reschedule](../../scripts/desktop/DesktopProbe.java) (f98074d, Linux ARM64, Temurin 25.0.5.1+2, JavaFX 27.0.1.1, Xvfb, isolated network) · Changing from one to two seconds cancelled the old deadline. One step arrived 1950–2350 ms after selection and no duplicate followed during the next 1450 ms. |
| REPLAY-04 | [Pause](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/main/java/de/neitzel/nchess/GamePlayback.java#L54-L58) · [Seek](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/main/java/de/neitzel/nchess/GamePlayback.java#L83-L91) · [Interruption paths](implementation.md#interruptions) | [Start check](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/main/java/de/neitzel/nchess/DesktopChecks.java#L263-L268) checks the initial position immediately. The [local desktop check](../../src/main/java/de/neitzel/nchess/DesktopChecks.java#L296-L341) also pauses after the first automatic move in a timed game. It checks ply one, the board after **1. e4** and **Abspielen** immediately and again after one second at **0,5 s** per move. [Return to game](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/main/java/de/neitzel/nchess/DesktopChecks.java#L278-L281) restarts replay and chooses **Zur Partie**. The button returns to **Abspielen**. The [four navigation cases](../../src/main/java/de/neitzel/nchess/DesktopChecks.java#L343-L347) stay in review. [Assertions](../../src/main/java/de/neitzel/nchess/DesktopChecks.java#L402-L428) observe **Abspielen** when the cursor changes, then check the target board, ply and button immediately and after a second. [Replay pause](../../src/main/java/de/neitzel/nchess/DesktopChecks.java#L329-L341) leaves White losing time and Black unchanged. In a fresh game the [clock button](../../src/main/java/de/neitzel/nchess/DesktopChecks.java#L349-L361) freezes both times while replay advances automatically from **1. e4** to **1... e5**. [Drawing check](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/main/java/de/neitzel/nchess/DesktopChecks.java#L273-L277) checks marks while already paused. The probe added a mark during playback and checked manual pause, navigation and tab changes. [drawing](../../scripts/desktop/DesktopProbe.java) (f98074d, Linux ARM64, Temurin 25.0.5.1+2, JavaFX 27.0.1.1, Xvfb, isolated network) · A visible personal ring stopped active playback at ply one immediately and after 1100 ms. An uninterrupted control advanced. [leaveNotation](../../scripts/desktop/DesktopProbe.java) (f98074d, Linux ARM64, Temurin 25.0.5.1+2, JavaFX 27.0.1.1, Xvfb, isolated network) · Switching from Notation stopped playback, preserved the hidden cursor across two intervals and restored the first board without resuming. The control advanced. |
| REPLAY-05 | [Target matching](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/main/java/de/neitzel/nchess/GameViewModel.java#L378-L394) | [Black start and invalid targets](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/test/java/de/neitzel/nchess/NavigationTest.java#L28-L53) · [Localized notation and unchanged PGN](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/test/java/de/neitzel/nchess/NavigationTest.java#L55-L83) [invalidJump](../../scripts/desktop/DesktopProbe.java) (f98074d, Linux ARM64, Temurin 25.0.5.1+2, JavaFX 27.0.1.1, Xvfb, isolated network) · Malformed and out-of-range actions signalled invalid input and stopped playback without focus changes. Board, cursor and line held past the tick. A valid action reached ply two. |
| REPLAY-06 | [End detection](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/main/java/de/neitzel/nchess/GameViewModel.java#L357-L369) and [stop listener](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/main/java/de/neitzel/nchess/GamePlayback.java#L22-L30) | [Completed game and PGN](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/main/java/de/neitzel/nchess/DesktopChecks.java#L260-L282) · The probe reached the last move with the game clock paused. [automatic](../../scripts/desktop/DesktopProbe.java) (f98074d, Linux ARM64, Temurin 25.0.5.1+2, JavaFX 27.0.1.1, Xvfb, isolated network) · The last tick returned to live once. After a further interval the next move extended the game and appeared immediately. [manual](../../scripts/desktop/DesktopProbe.java) (f98074d, Linux ARM64, Temurin 25.0.5.1+2, JavaFX 27.0.1.1, Xvfb, isolated network) · Zur Partie restored the fourth board immediately. The score held across the cancelled tick and a fifth move extended the game. [clocks](../../scripts/desktop/DesktopProbe.java) (f98074d, Linux ARM64, Temurin 25.0.5.1+2, JavaFX 27.0.1.1, Xvfb, isolated network) · The running clock lost time. Paused White and Black values stayed exact on automatic and manual return, immediately and after another 700 ms. |
| A2 · Open | [Menu callbacks](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/main/java/de/neitzel/nchess/MainView.java#L277-L280) | [Combined check](#check-replay-and-about) covers dismissal and selecting About. A regression expectation needs a decision. |

## Limits of the checks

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
