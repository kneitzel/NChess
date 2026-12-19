# Check an endgame goal

[Product handbook](../README.md) · [Review tactical exercises](tactics.md) · [Turn a completed game into personal questions](personal-review.md)

## Task
<!-- doc: id=endings.use kind=task audience=player -->
<!-- relates: END-01 END-02 -->

Choose **Lehre → Endspiele üben …**. Read the goal and side before moving. Try opposition, a pawn race or the final mating move. Use free play for alternatives. Check the half-move count separately from the positional goal.

## Functional specification

| ID | Starting point and action | Expected result |
| --- | --- | --- |
| END-01 | Load the endgame set | Twelve exercises include both colors and checked mating continuations. |
| END-02 | Compare identical boards with different half-move counts | The display distinguishes 99, 100 and 150 half-moves. |

## Implementation
<!-- doc: id=endings.design kind=implementation audience=developer -->
<!-- relates: END-01 END-02 -->

Exercise validates the supplied lines. TrainerPane reports the rule clock separately. Optional user-supplied local tablebase tools provide additional evidence for supported positions. See [the limits](../../README.md#endgame-practice).

[TrainerPane.java](../../src/main/java/de/neitzel/nchess/TrainerPane.java) · [Exercise.java](../../src/main/java/de/neitzel/nchess/Exercise.java)

## Operations
<!-- doc: id=endings.run kind=troubleshooting audience=operator -->
<!-- relates: END-01 END-02 -->

When no table result is available, retain the exercise and inspect the configured tool and data paths. Record the exact FEN and side. Do not extrapolate a reviewed rook ending to a nearby position.

## Verification by rule

| Rule | Code | Evidence and limits |
| --- | --- | --- |
| END-01 | [Exercise.java](../../src/main/java/de/neitzel/nchess/Exercise.java) | [EndingExerciseTest.java](../../src/test/java/de/neitzel/nchess/EndingExerciseTest.java#L28) · The test counts the entries and checks the legal replies after mating moves. |
| END-02 | [TrainerPane.java](../../src/main/java/de/neitzel/nchess/TrainerPane.java) | [EndingExerciseTest.java](../../src/test/java/de/neitzel/nchess/EndingExerciseTest.java#L68) · The test compares the claim and end messages. |

[Product handbook](../README.md)
