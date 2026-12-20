# Move, rotate and mark the board

[Product handbook](../README.md) · [Start and finish a game](game.md) · [Read and pause a game clock](clock.md)

## Task
<!-- doc: id=board.use kind=task audience=player -->
<!-- relates: BOARD-01 BOARD-02 BOARD-03 -->

Click the source and destination or drag a piece. With keyboard focus on the board use arrows and Enter or Space. Press Escape before dropping to cancel. Choose Q, R, B or N for promotion.

**Brett drehen** changes your viewpoint. Right-click for a ring or drag with the right button for an arrow. Press **M** or use **A** at each endpoint with the keyboard. Delete clears your drawings. Use a study comment for an observation that must survive a position change.

## Functional specification

| ID | Starting point and action | Expected result |
| --- | --- | --- |
| BOARD-01 | Flip the initial board | Orientation changes while the position object stays the same. |
| BOARD-02 | Drag a legal move on the live board | The live game accepts it and shows the last move. |
| BOARD-03 | Clear the player drawings when an engine arrow is shown | Engine arrows survive removal of user drawings. |

## Implementation
<!-- doc: id=board.design kind=implementation audience=developer -->
<!-- relates: BOARD-01 BOARD-02 BOARD-03 -->

The chessfx board supplies input and renders the selected live or study position. Solid engine markings and temporary drawings have separate lifetimes. MainView applies the color theme. GameViewModel keeps orientation separate from position.

[MainView.java](../../src/main/java/de/neitzel/nchess/MainView.java) · [NotationPane.java](../../src/main/java/de/neitzel/nchess/NotationPane.java)

## Operations
<!-- doc: id=board.run kind=troubleshooting audience=operator -->
<!-- relates: BOARD-01 BOARD-02 BOARD-03 -->

Compare board input with the move list. If the board refuses input, check for a completed game, replay position, paused clock or computer turn. Test keyboard interaction with focus on the board. Verify the last move after rotating.

## Verification by rule

| Rule | Code | Evidence and limits |
| --- | --- | --- |
| BOARD-01 | [GameViewModel.java](../../src/main/java/de/neitzel/nchess/GameViewModel.java#L163) | [GameViewModelTest.java](../../src/test/java/de/neitzel/nchess/GameViewModelTest.java#L28) · The model test checks both orientation and identity. |
| BOARD-02 | [MainView.java](../../src/main/java/de/neitzel/nchess/MainView.java#L191) | [DesktopChecks.java](../../src/main/java/de/neitzel/nchess/DesktopChecks.java#L60) · The packaged desktop check drags f2 to f3 and reads the marking. |
| BOARD-03 | [MainView.java](../../src/main/java/de/neitzel/nchess/MainView.java#L191) | Exercise both layers together and inspect the rendered board after Delete. [layers](../../scripts/desktop/DesktopProbe.java) (f98074d, Linux ARM64, Temurin 25.0.5.1+2, JavaFX 27.0.1.1, Xvfb, isolated network) · Delete removed the ring and personal arrow. The rendered engine shaft and tip retained their endpoints and label, board and study node. |

[Product handbook](../README.md)
