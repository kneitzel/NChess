# Explore opening names and observations

[Product handbook](../README.md) · [Find a position across documents](search.md) · [Practise the Italian Game](italian.md)

## Task
<!-- doc: id=openings.use kind=task audience=player -->
<!-- relates: BOOK-01 BOOK-02 -->

From **Lehre** compare the recognized opening with the moves offered by the active sample. If the last name was seen earlier, return to that position to inspect its choices. Check which side the statistics describe. Follow a candidate in the study to keep the live game intact.

## Functional specification

| ID | Starting point and action | Expected result |
| --- | --- | --- |
| BOOK-01 | Move beyond a recognized opening | An earlier name is identified as such and its moves are not offered for the new position. |
| BOOK-02 | An invalid book replaces the selected file on disk | The failed update leaves the saved settings and current in-memory selection intact. |

## Implementation
<!-- doc: id=openings.design kind=implementation audience=developer -->
<!-- relates: BOOK-01 BOOK-02 -->

A bundled name dictionary labels positions. A separate local book supplies observations to teaching and the internal opponent. The selection can use a small authorized PGN or a prepared index. See [the input formats](../../README.md#exploring-openings-offline).

[KnowledgePane.java](../../src/main/java/de/neitzel/nchess/KnowledgePane.java) · [StudyKnowledge.java](../../src/main/java/de/neitzel/nchess/StudyKnowledge.java) · [LocalBook.java](../../src/main/java/de/neitzel/nchess/LocalBook.java)

## Operations
<!-- doc: id=openings.run kind=troubleshooting audience=operator -->
<!-- relates: BOOK-01 BOOK-02 -->

If the displayed source has reverted to the teaching sample, check availability and the recorded digest before replacing the selection. A changed file at the same path requires a deliberate update. Preserve a working copy until the new selection is verified.

## Verification by rule

| Rule | Code | Evidence and limits |
| --- | --- | --- |
| BOOK-01 | [KnowledgePane.java](../../src/main/java/de/neitzel/nchess/KnowledgePane.java) | [LocalBookTest.java](../../src/test/java/de/neitzel/nchess/LocalBookTest.java#L33) · The test checks the label and empty candidate list. |
| BOOK-02 | [LocalBook.java](../../src/main/java/de/neitzel/nchess/LocalBook.java) | [LocalBookTest.java](../../src/test/java/de/neitzel/nchess/LocalBookTest.java#L81) · The test compares settings bytes and the original active object. |

[Product handbook](../README.md)
