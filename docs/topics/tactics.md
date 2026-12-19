# Review tactical exercises

[Product handbook](../README.md) · [Practise the Italian Game](italian.md) · [Check an endgame goal](endings.md)

## Task
<!-- doc: id=tactics.use kind=task audience=player -->
<!-- relates: TACT-01 TACT-02 -->

Choose **Lehre → Taktik üben …**. Filter by motif or previous difficulty. Try to identify the threat before moving. Compare the reply with the suggested plan. Suspend a card temporarily if you want to focus on others. Show suspended cards to restore it.

## Functional specification

| ID | Starting point and action | Expected result |
| --- | --- | --- |
| TACT-01 | A card needs review and is suspended | It stays excluded after restart. Restoring it preserves the prior review state. |
| TACT-02 | A one-move mate has two valid answers | Both mating choices are accepted for that card. |

## Implementation
<!-- doc: id=tactics.design kind=implementation audience=developer -->
<!-- relates: TACT-01 TACT-02 -->

Exercise checks the authored choices against legal moves and tactical motifs. TrainingSession stores local history and exclusions. A mating exercise can have several acceptable answers. [The lesson notes](../../README.md#tactical-practice) identify the material.

[Exercise.java](../../src/main/java/de/neitzel/nchess/Exercise.java) · [TrainingSession.java](../../src/main/java/de/neitzel/nchess/TrainingSession.java)

## Operations
<!-- doc: id=tactics.run kind=troubleshooting audience=operator -->
<!-- relates: TACT-01 TACT-02 -->

If a question is missing, clear filters and check suspension before touching `tactics.progress`. For a disputed mate reproduce the position, side to move and every legal defense.

## Verification by rule

| Rule | Code | Evidence and limits |
| --- | --- | --- |
| TACT-01 | [TrainingSession.java](../../src/main/java/de/neitzel/nchess/TrainingSession.java) | [ExerciseTest.java](../../src/test/java/de/neitzel/nchess/ExerciseTest.java#L89) · The test rebuilds the session and compares exclusion and review flags. |
| TACT-02 | [Exercise.java](../../src/main/java/de/neitzel/nchess/Exercise.java) | [ExerciseTest.java](../../src/test/java/de/neitzel/nchess/ExerciseTest.java#L51) · The test checks the number of choices and evaluates mating moves. |

[Product handbook](../README.md)
