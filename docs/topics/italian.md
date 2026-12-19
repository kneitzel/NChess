# Practise the Italian Game

[Product handbook](../README.md) · [Explore opening names and observations](openings.md) · [Review tactical exercises](tactics.md)

## Task
<!-- doc: id=italian.use kind=task audience=player -->
<!-- relates: ITAL-01 ITAL-02 -->

Choose **Lehre → Italienisch üben …** and a side. Try a move before using either hint. Restart from the decision to compare another continuation. Use free play to explore and return to the exercise to resume the question.

## Functional specification

| ID | Starting point and action | Expected result |
| --- | --- | --- |
| ITAL-01 | Load the bundled lesson and traverse every annotated branch | The branches are legal and reach the expected nine endpoints. |
| ITAL-02 | Resume a partially answered question | The selected question, first attempt and hint count survive reopening. |

## Implementation
<!-- doc: id=italian.design kind=implementation audience=developer -->
<!-- relates: ITAL-01 ITAL-02 -->

The annotated lesson supplies a tree and six decision cards. TrainingSession tracks the selected question, first attempt and hint state for each side. The [lesson source and attribution](../../README.md#italian-game-lesson) belong with any permitted redistribution.

[TrainerPane.java](../../src/main/java/de/neitzel/nchess/TrainerPane.java) · [TrainingSession.java](../../src/main/java/de/neitzel/nchess/TrainingSession.java)

## Operations
<!-- doc: id=italian.run kind=troubleshooting audience=operator -->
<!-- relates: ITAL-01 ITAL-02 -->

On reopening inspect the side and current decision. A free-play continuation is temporary. Preserve `italian.progress` before testing migration. If validation fails restore matching lesson assets from the corresponding build.

## Verification by rule

| Rule | Code | Evidence and limits |
| --- | --- | --- |
| ITAL-01 | [StudyKnowledge.java](../../src/main/java/de/neitzel/nchess/StudyKnowledge.java) | [ItalianStudyTest.java](../../src/test/java/de/neitzel/nchess/ItalianStudyTest.java#L67) · The traversal checks legal moves, terminal positions and shared junctions. |
| ITAL-02 | [TrainingSession.java](../../src/main/java/de/neitzel/nchess/TrainingSession.java) | [TrainingSessionTest.java](../../src/test/java/de/neitzel/nchess/TrainingSessionTest.java#L57) · The test reopens the progress file and compares the stored state. |

[Product handbook](../README.md)
