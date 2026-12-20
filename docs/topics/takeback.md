# Return to an earlier decision

[Product handbook](../README.md) · [Read and pause a game clock](clock.md) · [Set up a position](position.md)

## Task
<!-- doc: id=takeback.use kind=task audience=player -->
<!-- relates: UNDO-01 UNDO-02 -->

Against the computer choose **Zug zurücknehmen** to return to the start of your turn. **Wiederholen** restores that decision and the reply if it had already arrived. A timed game stays paused until **Fortsetzen**.

To explore a line without replacing your continuation, use **Hier üben** instead. A legal alternative in live play discards the remaining redo steps.

## Functional specification

| ID | Starting point and action | Expected result |
| --- | --- | --- |
| UNDO-01 | Undo and redo a completed timed turn | The recorded line and both clock values return in a paused state. |
| UNDO-02 | After undo attempt an illegal move and then a legal alternative | Only the legal alternative clears redo. |

## Implementation
<!-- doc: id=takeback.design kind=implementation audience=developer -->
<!-- relates: UNDO-01 UNDO-02 -->

TurnHistory records decision boundaries including time and whose turn it was. A partial decision may contain only the human move. Undo invalidates pending computer work. Redo restores recorded moves rather than asking a new search to reconstruct a completed reply.

[LocalGameSession.java](../../src/main/java/de/neitzel/nchess/LocalGameSession.java) · [TurnHistory.java](../../src/main/java/de/neitzel/nchess/TurnHistory.java)

## Operations
<!-- doc: id=takeback.run kind=troubleshooting audience=operator -->
<!-- relates: UNDO-01 UNDO-02 -->

If the opponent appears to move twice, compare the move list at the boundary, the pending search and the active clock. Preserve a checkpoint before changing branches. Compare a fresh turn with an undo while the computer is still thinking.

## Verification by rule

| Rule | Code | Evidence and limits |
| --- | --- | --- |
| UNDO-01 | [TurnHistory.java](../../src/main/java/de/neitzel/nchess/TurnHistory.java) | [TakebackTest.java](../../src/test/java/de/neitzel/nchess/TakebackTest.java#L111) · The helper compares moves, active side, clock readings and position count. |
| UNDO-02 | [LocalGameSession.java](../../src/main/java/de/neitzel/nchess/LocalGameSession.java) | [TakebackTest.java](../../src/test/java/de/neitzel/nchess/TakebackTest.java#L132) · The test checks redo eligibility before and after the branch. |

[Product handbook](../README.md)
