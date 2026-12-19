# Reviewing moves in Notation

[Replay home](README.md) · [Player guide contents](../README.md#player-guide) · [Troubleshooting](operations.md#troubleshooting)

## Inspect a position
<!-- doc: id=replay.inspect kind=task audience=player -->
<!-- relates: REPLAY-01 REPLAY-02 REPLAY-04 REPLAY-06 -->

**Check the game clock first.** Looking back leaves a running clock active
and the computer can still reply. To stop time in a timed game, choose
**Uhr pausieren**. Use **Fortsetzen** when ready to continue play.

1. Open **Notation** in a local game with at least one move. The **Nr.**
   column gives the turn number. **Weiß** and **Schwarz** show the moves.
2. Select a move to see the position after it. **Rückblick** identifies
   an earlier position. Choose **Anfang** to see the starting board.
3. Use the **←** and **→** buttons to move one half-move at a time.
   The board cannot accept a new move while showing an earlier position.
4. Choose **Zur Partie** or select the last move. Look for **Aktuelle
   Stellung**. You can play again if the game and turn allow it.

To try a different move from an earlier position, use
[Hier üben](../../README.md#reviewing-and-practising-a-game).

## Play and pause
<!-- doc: id=replay.play kind=task audience=player -->
<!-- relates: REPLAY-03 REPLAY-04 REPLAY-06 -->

1. In **Notation**, choose a delay per half-move. The choices are **0,5 s**,
   **1 s** (default), **2 s** and **4 s**.
2. Choose **Abspielen**. From **Aktuelle Stellung** this shows the starting
   position first. To start partway through, select an earlier move first.
3. Choose **Pause** to hold the displayed position. Change the speed if
   needed. Choose **Abspielen** again to continue.
4. At the end, **Aktuelle Stellung** returns automatically. To watch the
   game again, choose **Abspielen**.

To replay only the last few moves, [jump to a move](#jump-to-a-move) before starting.

**Pause** controls the replay only. If a menu interrupts playback, follow
[Resume after opening a menu](#resume-after-opening-a-menu).

## Jump to a move
<!-- doc: id=replay.jump kind=task audience=player -->
<!-- relates: REPLAY-04 REPLAY-05 -->

In **Notation**, focus **Zug …**, type the move number and press Enter.
Focusing the field pauses playback. A successful jump clears the field.

| Input | Position shown |
| --- | --- |
| `12.` | After White's twelfth move |
| `12...` | After Black's twelfth move |
| `12` | After the first recorded move of turn 12, even if Black started |

Use three periods for Black. If the field shows an error, check the selected
text and the actual move list. Replace the input with an existing number.
The [Black-to-move example](README.md#worked-examples) explains an empty White cell.

## Resume after opening a menu
<!-- doc: id=replay.resume kind=task audience=player -->
<!-- relates: REPLAY-03 REPLAY-04 ABOUT-01 -->

If you opened [About NChess](../about/guide.md#open-and-close-the-window),
close it with **Esc** or **Schließen** to return to the main window.
Check the game clock separately before resuming.

After using **Datei** or **Hilfe**, check the replay button in **Notation**.
If it reads **Abspielen** and the caption still says **Rückblick**, choose
**Abspielen** to continue from there. If you see **Aktuelle Stellung**,
select the earlier move first to avoid starting over.

[Player guide contents](../README.md#player-guide) · [Replay home](README.md) · [Troubleshooting](operations.md#troubleshooting)
