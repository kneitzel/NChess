# Replaying a game

[All capabilities](../README.md#by-capability) · [Functional specification contents](../README.md#functional-specification) · [Player guide](guide.md) · [Implementation](implementation.md) · [Operations and checks](operations.md)

**Development version 1.0.1-SNAPSHOT** · Checked 19 December 2026 against
[7259761](https://github.com/kneitzel/NChess/tree/725976148c7b2646aae9b52fc538a1eb50baf4d6).

In **Notation**, a player can inspect positions in an ongoing or finished
local game. The move list and board follow the selected position. The
original game keeps its moves, result and time control. The separate
[practice and takeback commands](../../README.md#reviewing-and-practising-a-game),
study variations and engine previews are outside this chapter.

## Terms and boundaries

- A **half-move** (ply) is one move by one side. A numbered turn can
  contain two half-moves. A game can start with Black or end after White.
- The **current position** is the latest position of the played game,
  even after the game ends. **Review** displays an earlier position.
- **Replay** advances the review automatically. Its interval controls
  how long a position is shown. The **game clock** measures each player's
  remaining time in a timed game.

## Functional specification

| ID | Starting state and action | Expected outcome |
| --- | --- | --- |
| REPLAY-01 | [Select a move or step through the score](guide.md#inspect-a-position). | Each occupied **Weiß** or **Schwarz** cell identifies the position after that half-move. **Anfang** selects the game's starting position. The arrows move one half-move at a time. |
| REPLAY-02 | Inspect an earlier position in a running game. | The board is read-only. Browsing does not take back a move, alter the recorded line or suspend the clock or computer. A reply can extend the line during review. |
| REPLAY-03 | [Start or resume playback](guide.md#play-and-pause). | With no moves, playback is unavailable. From the current position it starts at the beginning. From review it continues from the displayed position. Each interval advances one half-move. Changing speed restarts the delay at the same position. |
| REPLAY-04 | [Pause or navigate manually](guide.md#play-and-pause). | **Pause** cancels automatic advancement at the displayed position. Manual navigation cancels it before selecting a position. The game clock has its own control. Adding a drawing or leaving **Notation** also stops playback. |
| REPLAY-05 | [Jump to a move](guide.md#jump-to-a-move). | Match the turn number and optional side in the played line. A bare number selects the first available side. An invalid or absent target leaves the position unchanged and playback stopped. |
| REPLAY-06 | Reach the last recorded half-move or choose **Zur Partie**. | Automatic playback stops. The board follows the current game again. A finished game stays finished and a paused clock stays paused. |

## Menu interruption
<!-- doc: id=replay.menu kind=observation audience=reviewer,developer -->
<!-- relates: REPLAY-04 ABOUT-01 -->

**A2 · Observed, awaiting a product decision.** Showing **Datei** or
**Hilfe** paused replay before a command was chosen. Dismissing the menu
left it paused. The next step is to decide whether showing a menu should
interrupt replay or whether a command must be selected. The answer applies
to both menus, including [opening About](../about/guide.md#open-and-close-the-window).
The [combined check](operations.md#check-replay-and-about) records the current
behavior separately from the six requirements.

## Worked examples
<!-- doc: id=replay.examples kind=example audience=player,reviewer -->
<!-- relates: REPLAY-02 REPLAY-03 REPLAY-05 REPLAY-06 -->

**A timed game.** After `1. e4 e5 2. Nf3 Nc6`, select `1...`. The board
shows the position after Black's first move. White's live clock continues
to count down. Start replay and two steps later the board is current
again, assuming neither player added a move.

**Black starts on turn 42.** In a game starting with `42... Kd7 43. O-O Kc6`,
`42` and `42...` both reach the position after Black's first move. Entering
`42.` fails because the game contains no White move on that turn. Selecting
`43...` returns to the current position.

## Implementation and evidence

Follow the [cursor and timer](implementation.md#cursor-and-timer) or
[trace the rules to code and tests](operations.md#verification-by-rule).
The [test limits](operations.md#limits-of-the-checks) distinguish automated
checks from observations on one desktop.
