# Exchange games and variations

[Product handbook](../README.md) · [Set up a position](position.md) · [Edit a study and recover work](study.md)

## Task
<!-- doc: id=pgn.use kind=task audience=player -->
<!-- relates: PGN-01 PGN-02 -->

Choose **Datei → PGN öffnen** for a file or **PGN einfügen** for clipboard text. Review the report and select the intended game. Open it in analysis and inspect a side line and a comment.

Use **PGN exportieren** or **PGN kopieren** with the correct tab active. The game supplies its played line and analysis supplies its tree. For a clock and redo history use **Spielstand speichern**.

## Functional specification

| ID | Starting point and action | Expected result |
| --- | --- | --- |
| PGN-01 | Export an edited variation and read it again | The nested move and its comment survive the round trip. |
| PGN-02 | An edit finishes while a PGN import is pending | The later import result cannot overwrite the edit. |

## Implementation
<!-- doc: id=pgn.design kind=implementation audience=developer -->
<!-- relates: PGN-01 PGN-02 -->

ArchiveActions parses outside the UI thread and checks the study revision before presenting the selection. MainView chooses the tree for export. The underlying notation remains international even with localized piece initials on screen.

[ArchiveActions.java](../../src/main/java/de/neitzel/nchess/ArchiveActions.java) · [PgnImportDialog.java](../../src/main/java/de/neitzel/nchess/PgnImportDialog.java)

## Operations
<!-- doc: id=pgn.run kind=troubleshooting audience=operator -->
<!-- relates: PGN-01 PGN-02 -->

Reopen an exported copy before sharing. Check tags, comments, nested variations and rights to the material. If the analysis changed during import save the current study and restart the import.

## Verification by rule

| Rule | Code | Evidence and limits |
| --- | --- | --- |
| PGN-01 | [ArchiveActions.java](../../src/main/java/de/neitzel/nchess/ArchiveActions.java#L162) | [InterchangeTest.java](../../src/test/java/de/neitzel/nchess/InterchangeTest.java#L28) · The test compares parsed moves, annotations and formatted output. |
| PGN-02 | [ArchiveActions.java](../../src/main/java/de/neitzel/nchess/ArchiveActions.java#L141) | Delay the read, edit a node, then finish the import and inspect the warning and selection. [lateImport](../../scripts/desktop/DesktopProbe.java) (f98074d, Linux ARM64, Temurin 25.0.5.1+2, JavaFX 27.0.1.1, Xvfb, isolated network) · A latch held the import during a node annotation. The warning appeared without selection or replacement, and the edited tree and cursor survived. The clean control opened once. |

[Product handbook](../README.md)
