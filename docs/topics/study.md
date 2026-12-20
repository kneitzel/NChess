# Edit a study and recover work

[Product handbook](../README.md) · [Exchange games and variations](pgn.md) · [Interpret and retain a finding](analysis.md)

## Task
<!-- doc: id=study.use kind=task audience=player -->
<!-- relates: STUDY-01 STUDY-02 -->

Open **Analyse**. To start from the live game choose **Laufende Partie kopieren** and confirm. Select an earlier move and play an alternative. Add a comment and check which node owns it. Undo and redo the edit before returning to the main line.

Use **Bearbeiten → Dokument speichern unter …** for an explicit copy. **Autosicherung öffnen** retrieves the last recovery document. Inspect the tree before saving it under a new name.

## Functional specification

| ID | Starting point and action | Expected result |
| --- | --- | --- |
| STUDY-01 | Undo and redo an annotated branch | The restored node retains its identity and annotations. |
| STUDY-02 | Change an analysis copy | The original game keeps its moves and position. |

## Implementation
<!-- doc: id=study.design kind=implementation audience=developer -->
<!-- relates: STUDY-01 STUDY-02 -->

StudyViewModel keeps the selected node and revision in an independent variation tree. ArchiveActions writes a recovery snapshot through an ordered worker. Analysis and teaching tools consume the selection without editing the live position.

[StudyPane.java](../../src/main/java/de/neitzel/nchess/StudyPane.java) · [AnnotationDialog.java](../../src/main/java/de/neitzel/nchess/AnnotationDialog.java) · [ArchiveActions.java](../../src/main/java/de/neitzel/nchess/ArchiveActions.java)

## Operations
<!-- doc: id=study.run kind=troubleshooting audience=operator -->
<!-- relates: STUDY-01 STUDY-02 -->

Before recovery preserve the current file. Distinguish an older automatic snapshot from a deliberately saved version by inspecting the branch, cursor and annotations. A recovery file is a single fallback, so keep separate copies for milestones.

## Verification by rule

| Rule | Code | Evidence and limits |
| --- | --- | --- |
| STUDY-01 | [StudyViewModel.java](../../src/main/java/de/neitzel/nchess/StudyViewModel.java) | [StudyViewModelTest.java](../../src/test/java/de/neitzel/nchess/StudyViewModelTest.java#L25) · The regression checks parent, child, selection and comments. |
| STUDY-02 | [StudyPane.java](../../src/main/java/de/neitzel/nchess/StudyPane.java#L148) | [StudyViewModelTest.java](../../src/test/java/de/neitzel/nchess/StudyViewModelTest.java#L63) · The live model is inspected after editing the copy. |

[Product handbook](../README.md)
