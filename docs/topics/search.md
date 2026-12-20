# Find a position across documents

[Product handbook](../README.md) · [Store games and import an optional download](archive.md) · [Explore opening names and observations](openings.md)

## Task
<!-- doc: id=search.use kind=task audience=player -->
<!-- relates: FIND-01 FIND-02 -->

Set the analysis board to the position of interest. Open **Stellung und Struktur suchen …** and select a single authorized collection. Start with exact direct search. Turn off exact matching to select dimensions such as material or the previous move's motif.

For frequent queries use the index. Open a hit and check its main-line context. A comparison or reference document opens as an independent copy. **Index löschen …** removes the cache for the selected category.

## Functional specification

| ID | Starting point and action | Expected result |
| --- | --- | --- |
| FIND-01 | A reference result opens successfully | The copy has a fresh identity independent of the source. |
| FIND-02 | A result changes between search and opening | The dialog requests a fresh search on failed validation. |

## Implementation
<!-- doc: id=search.design kind=implementation audience=developer -->
<!-- relates: FIND-01 FIND-02 -->

SearchDialog supplies the query position and filters to the library index. The dialog owns cancellation and presents the resulting hits. External collections get a fresh document identity on opening.

[SearchDialog.java](../../src/main/java/de/neitzel/nchess/SearchDialog.java) · [ArchiveActions.java](../../src/main/java/de/neitzel/nchess/ArchiveActions.java)

## Operations
<!-- doc: id=search.run kind=troubleshooting audience=operator -->
<!-- relates: FIND-01 FIND-02 -->

Use a small disposable collection to compare direct and indexed results. Remove a source and rerun. If a hit became stale refresh the search. Clear the appropriate private index when removing originals. Recovery documents and backups require separate handling.

## Verification by rule

| Rule | Code | Evidence and limits |
| --- | --- | --- |
| FIND-01 | [SearchDialog.java](../../src/main/java/de/neitzel/nchess/SearchDialog.java#L161) | Open one reference twice and compare the document IDs and original bytes. [identities](../../scripts/desktop/DesktopProbe.java) (f98074d, Linux ARM64, Temurin 25.0.5.1+2, JavaFX 27.0.1.1, Xvfb, isolated network) · Two opens in each external category returned distinct IDs at the matched node. Local edits did not leak and source bytes and ID stayed unchanged. Only the native directory chooser was substituted. |
| FIND-02 | [SearchDialog.java](../../src/main/java/de/neitzel/nchess/SearchDialog.java#L168) | Change a disposable matched document before opening the hit and verify that no stale tree replaces the study. [staleHit](../../scripts/desktop/DesktopProbe.java) (f98074d, Linux ARM64, Temurin 25.0.5.1+2, JavaFX 27.0.1.1, Xvfb, isolated network) · Replacing a matched document produced the exact stale-hit warning and preserved the pending study. A fresh query returned zero hits, then restoring the original permitted a successful open. |

[Product handbook](../README.md)
