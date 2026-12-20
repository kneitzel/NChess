# Start and finish a game

[Product handbook](../README.md) · [Move, rotate and mark the board](board.md)

## Task
<!-- doc: id=game.use kind=task audience=player -->
<!-- relates: GAME-01 GAME-02 -->

Choose **Neue Partie**. Leave **Start-FEN** empty for the standard setup. Clear **Gegen Computer spielen** to share the board. Against the computer choose your color and strength. Check **Bedenkzeit** before **Partie starten**. Save the previous game first if you need it again.

Use the status line to follow whose turn it is. **Remis reklamieren** checks a claim. **Remis vereinbaren** requests agreement. To resign, return to live play and confirm **Aufgeben**.

## Functional specification

| ID | Starting point and action | Expected result |
| --- | --- | --- |
| GAME-01 | Complete a shared game with checkmate | The result identifies the winner and subsequent human moves are refused. |
| GAME-02 | A search from an earlier turn completes after a restart | The stale reply cannot alter the new game. |

## Implementation
<!-- doc: id=game.design kind=implementation audience=developer -->
<!-- relates: GAME-01 GAME-02 -->

MainView submits a validated setup to GameViewModel. LocalGameSession owns the move sequence, outcome and current computer turn. The board projects this state. Changing the board orientation does not change the side to move.

[NewGameDialog.java](../../src/main/java/de/neitzel/nchess/NewGameDialog.java) · [GameSetup.java](../../src/main/java/de/neitzel/nchess/GameSetup.java)

## Operations
<!-- doc: id=game.run kind=troubleshooting audience=operator -->
<!-- relates: GAME-01 GAME-02 -->

For a short local check use two human players and play 1. f3 e5 2. g4 Qh4#. Expect checkmate, a final black move in notation and a locked board. If resignation is unavailable, check the selected tab, replay cursor and result.

## Verification by rule

| Rule | Code | Evidence and limits |
| --- | --- | --- |
| GAME-01 | [LocalGameSession.java](../../src/main/java/de/neitzel/nchess/LocalGameSession.java) | [LocalGameSessionTest.java](../../src/test/java/de/neitzel/nchess/LocalGameSessionTest.java#L48) · The test checks the result and an attempted continuation. |
| GAME-02 | [GameViewModel.java](../../src/main/java/de/neitzel/nchess/GameViewModel.java) | [LocalGameSessionTest.java](../../src/test/java/de/neitzel/nchess/LocalGameSessionTest.java#L59) · The test checks the response status and the new move list. |

[Product handbook](../README.md)
