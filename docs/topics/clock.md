# Read and pause a game clock

[Product handbook](../README.md) · [Move, rotate and mark the board](board.md) · [Return to an earlier decision](takeback.md)

## Task
<!-- doc: id=clock.use kind=task audience=player -->
<!-- relates: TIME-01 TIME-02 -->

Select a timed game. Use **Uhr pausieren** before stepping away and **Fortsetzen** when ready. Watching a replay can consume live time. Opening the analysis tab pauses live play. Returning to the game leaves it paused.

With a two-second increment, a player who starts with ten seconds and spends three seconds on a legal move has nine left. An illegal attempt earns no increment.

## Functional specification

| ID | Starting point and action | Expected result |
| --- | --- | --- |
| TIME-01 | Try an illegal move, then make a valid timed move | The illegal attempt consumes time. The valid move receives the increment. |
| TIME-02 | A player flags against a bare king | The game ends as a time-forfeit draw in this case. |

## Implementation
<!-- doc: id=clock.design kind=implementation audience=developer -->
<!-- relates: TIME-01 TIME-02 -->

LocalGameSession samples the active clock when processing a move or timeout. GameViewModel exposes a snapshot. Replay timing and the live clock have distinct owners. See [the combined check](../replay/operations.md#check-replay-and-about).

[GameSetup.java](../../src/main/java/de/neitzel/nchess/GameSetup.java) · [MainView.java](../../src/main/java/de/neitzel/nchess/MainView.java)

## Operations
<!-- doc: id=clock.run kind=troubleshooting audience=operator -->
<!-- relates: TIME-01 TIME-02 -->

To reproduce a clock issue record the time control, active side, board mode and both readings before and after the action. Compare a rejected move with a legal one. Keep elapsed time and increment separate when interpreting a checkpoint.

## Verification by rule

| Rule | Code | Evidence and limits |
| --- | --- | --- |
| TIME-01 | [GameViewModel.java](../../src/main/java/de/neitzel/nchess/GameViewModel.java#L195) | [GameCheckpointTest.java](../../src/test/java/de/neitzel/nchess/GameCheckpointTest.java#L45) · The test uses a controlled clock and checks both balances. |
| TIME-02 | [LocalGameSession.java](../../src/main/java/de/neitzel/nchess/LocalGameSession.java) | [GameCheckpointTest.java](../../src/test/java/de/neitzel/nchess/GameCheckpointTest.java#L67) · The fixture compares a normal timeout with a bare opposing king. |

[Product handbook](../README.md)
