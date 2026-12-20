# How NChess restores a local game

## Save and restore boundaries
<!-- doc: id=checkpoints.flow kind=implementation audience=developer -->
<!-- relates: SAVE-01 SAVE-02 SAVE-03 -->

The [file chooser](../../src/main/java/de/neitzel/nchess/MainView.java#L460-L484) dispatches to
[GameViewModel](../../src/main/java/de/neitzel/nchess/GameViewModel.java#L273-L296). On successful load,
the view clears drawings and selects the first tab. Cancelling the file
chooser skips the file operation.

[GameCheckpoint](../../src/main/java/de/neitzel/nchess/GameCheckpoint.java#L50-L81) writes schema 2 with
starting position, moves, setup, result, clock values and undo/redo history.
It writes a temporary file beside the target, requests atomic replacement
and removes the temporary file in a finally block.

The [reader](../../src/main/java/de/neitzel/nchess/GameCheckpoint.java#L91-L120) supports schema 1 with
reconstructed history boundaries. [LocalGameSession](../../src/main/java/de/neitzel/nchess/LocalGameSession.java#L99-L120)
checks the reconstructed game against clock and history before replacing
the current state. The restored clock starts paused.

```mermaid
flowchart LR
  View[MainView] --> VM[GameViewModel]
  VM --> File[GameCheckpoint]
  VM --> Session[LocalGameSession]
  Session --> History[TurnHistory]
  Session --> Clock[GameClock]
```

[Return to specification](README.md)
