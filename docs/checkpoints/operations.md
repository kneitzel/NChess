# Checkpoint operations

## Rehearse recovery
<!-- doc: id=checkpoints.recovery kind=troubleshooting audience=operator,player -->
<!-- relates: SAVE-01 SAVE-02 SAVE-03 -->

Use a disposable game and a fresh directory. Record the position and both
times before reopening. Check that the restored game waits for **Fortsetzen**.
Preserve the previous good file when testing a failed save. A target folder
must allow temporary files and the requested replacement operation.
If a checkpoint cannot be read, keep the original bytes and use a known
good copy. Do not edit the schema to bypass validation.

## Verification by rule

| Rule | Implementation | Evidence and limits |
| --- | --- | --- |
| SAVE-01 | [Paused restore](../../src/main/java/de/neitzel/nchess/LocalGameSession.java#L99-L120) | [Timed round trip](../../src/test/java/de/neitzel/nchess/GameCheckpointTest.java#L40-L64) restores both times after a simulated day. The test drives the model. |
| SAVE-02 | [Read and validate](../../src/main/java/de/neitzel/nchess/GameCheckpoint.java#L91-L120) | [Damaged future and unknown schema](../../src/test/java/de/neitzel/nchess/TakebackTest.java#L355-L370) exercise rejection. The desktop alert still needs a UI assertion. |
| SAVE-03 | [Write then move](../../src/main/java/de/neitzel/nchess/GameCheckpoint.java#L72-L81) | [Unreplaceable target](../../src/test/java/de/neitzel/nchess/TakebackTest.java#L371-L376) preserves the protected file. The save alert and filesystem variants remain unchecked. |

On 19 December 2026 the NChess JVM suite passed all 57 tests on macOS.
The desktop picker and error dialogs were not exercised in this JVM run.
