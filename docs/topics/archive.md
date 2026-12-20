# Store games and import an optional download

[Product handbook](../README.md) · [Configure an engine and notation](settings.md) · [Find a position across documents](search.md)

## Task
<!-- doc: id=archive.use kind=task audience=player -->
<!-- relates: ARCH-01 ARCH-02 -->

In **Analyse → Bearbeiten** inspect the game tags before **Im Partiearchiv speichern**. Use **Partiearchiv durchsuchen** to reopen a document. Keep your original PGN until you have verified the local copy.

For your own completed standard games the optional Lichess dialog requests a selected UTC interval. Review what leaves the computer and confirm each request. Close to stop. Use local PGN when offline.

## Functional specification

| ID | Starting point and action | Expected result |
| --- | --- | --- |
| ARCH-01 | A downloaded page is truncated | The incomplete page adds no archive entry. An explicit fresh request can succeed. |
| ARCH-02 | The service requests a longer delay | The importer respects the requested deadline before retry. |

## Implementation
<!-- doc: id=archive.design kind=implementation audience=developer -->
<!-- relates: ARCH-01 ARCH-02 -->

ArchiveActions separates document IO from the active tree. LichessImport handles a bounded interval and a retry deadline. The [download instructions](../../README.md#optional-lichess-download) describe account, privacy and interruption limits.

[ArchiveActions.java](../../src/main/java/de/neitzel/nchess/ArchiveActions.java) · [LichessDialog.java](../../src/main/java/de/neitzel/nchess/LichessDialog.java) · [ArchiveDialog.java](../../src/main/java/de/neitzel/nchess/ArchiveDialog.java)

## Operations
<!-- doc: id=archive.run kind=troubleshooting audience=operator -->
<!-- relates: ARCH-01 ARCH-02 -->

On rate limiting respect the displayed wait. For an oversized interval narrow the selection. After an interrupted page check the archive before retrying. Do not copy private archives into shared lesson packages.

## Verification by rule

| Rule | Code | Evidence and limits |
| --- | --- | --- |
| ARCH-01 | [LichessImport.java](../../src/main/java/de/neitzel/nchess/LichessImport.java) | [LichessImportTest.java](../../src/test/java/de/neitzel/nchess/LichessImportTest.java#L107) · The test injects a truncated page and reopens the archive. |
| ARCH-02 | [LichessImport.java](../../src/main/java/de/neitzel/nchess/LichessImport.java) | [LichessImportTest.java](../../src/test/java/de/neitzel/nchess/LichessImportTest.java#L92) · A controlled response and clock exercise the wait offline. |

[Product handbook](../README.md)
