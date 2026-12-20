# Set up a position

[Product handbook](../README.md) · [Return to an earlier decision](takeback.md) · [Exchange games and variations](pgn.md)

## Task
<!-- doc: id=position.use kind=task audience=player -->
<!-- relates: FEN-01 FEN-02 -->

Use **Datei → FEN kopieren** to take the position currently shown. Use **FEN einfügen** or **Stellung bearbeiten** for a new setup. Review side to move, castling rights, en passant square and counters along with the pieces.

Choose play to start a new game with the existing game options or analysis for a new tree. Save your old work before switching. FEN describes a position. It cannot recover earlier repetition history or the players’ remaining times.

## Functional specification

| ID | Starting point and action | Expected result |
| --- | --- | --- |
| FEN-01 | Validate an invalid edited board | The invalid draft is rejected without replacing the open position. |
| FEN-02 | Copy FEN from a study that differs from live play | The clipboard describes the selected study position. |

## Implementation
<!-- doc: id=position.design kind=implementation audience=developer -->
<!-- relates: FEN-01 FEN-02 -->

The current study node or displayed game provides the source. PositionSetupDialog validates a complete draft. MainView builds a new game setup or a fresh study tree after acceptance.

[PositionSetupDialog.java](../../src/main/java/de/neitzel/nchess/PositionSetupDialog.java) · [MainView.java](../../src/main/java/de/neitzel/nchess/MainView.java)

## Operations
<!-- doc: id=position.run kind=troubleshooting audience=operator -->
<!-- relates: FEN-01 FEN-02 -->

Round-trip a known position with Black to move. Compare all six FEN fields and then make one legal move. If validation fails retain the current game and correct the draft. For an exact timed continuation use a checkpoint.

## Verification by rule

| Rule | Code | Evidence and limits |
| --- | --- | --- |
| FEN-01 | [PositionSetupDialog.java](../../src/main/java/de/neitzel/nchess/PositionSetupDialog.java) | [InterchangeTest.java](../../src/test/java/de/neitzel/nchess/InterchangeTest.java#L52) · The test checks a valid draft, invalid draft and unchanged model. |
| FEN-02 | [MainView.java](../../src/main/java/de/neitzel/nchess/MainView.java#L377) | Copy from both tabs with different positions and compare the clipboard text. [fen](../../scripts/desktop/DesktopProbe.java) (f98074d, Linux ARM64, Temurin 25.0.5.1+2, JavaFX 27.0.1.1, Xvfb, isolated network) · Three sentinel replacements matched all six FEN fields in study, live and study order. Board, node and score did not change. |

[Product handbook](../README.md)
