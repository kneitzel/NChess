# Configure an engine and notation

[Product handbook](../README.md) · [Interpret and retain a finding](analysis.md) · [Store games and import an optional download](archive.md)

## Task
<!-- doc: id=settings.use kind=task audience=player -->
<!-- relates: PREF-01 PREF-02 -->

Open **Einstellungen**. Choose the board theme, motion preference and **Figurenkürzel**. Set defaults for the next game. For an external engine select a local executable you trust and are entitled to run. Use **Integrierte Engine nutzen** to return to the built-in opponent.

If a file moved, choose the new location and save. Start a test game and inspect the reported engine. The piece initial in notation can change while PGN remains international.

## Functional specification

| ID | Starting point and action | Expected result |
| --- | --- | --- |
| PREF-01 | Restart after the selected executable goes missing | The stored settings load and the missing-engine condition is visible to the model. |
| PREF-02 | Replace an engine during search | The old move is discarded and the replacement can play. |

## Implementation
<!-- doc: id=settings.design kind=implementation audience=developer -->
<!-- relates: PREF-01 PREF-02 -->

AppSettings persists choices and distinguishes missing executable paths. The view and game session replace engine work when the configuration changes. PieceNotation affects presentation.

[SettingsDialog.java](../../src/main/java/de/neitzel/nchess/SettingsDialog.java) · [PieceNotation.java](../../src/main/java/de/neitzel/nchess/PieceNotation.java) · [AppSettings.java](../../src/main/java/de/neitzel/nchess/AppSettings.java)

## Operations
<!-- doc: id=settings.run kind=troubleshooting audience=operator -->
<!-- relates: PREF-01 PREF-02 -->

After restart check the executable and local book separately. Diagnose a missing external binary before changing the search limits. Compare the same legal move in the visible notation and exported text.

## Verification by rule

| Rule | Code | Evidence and limits |
| --- | --- | --- |
| PREF-01 | [AppSettings.java](../../src/main/java/de/neitzel/nchess/AppSettings.java) | [AppSettingsTest.java](../../src/test/java/de/neitzel/nchess/AppSettingsTest.java#L35) · The fixture checks the missing file and its later presence. |
| PREF-02 | [GameViewModel.java](../../src/main/java/de/neitzel/nchess/GameViewModel.java#L124) | [AppSettingsTest.java](../../src/test/java/de/neitzel/nchess/AppSettingsTest.java#L52) · The test checks stale and applied outcomes separately. |

[Product handbook](../README.md)
