# Schedule reviews and protect progress

[Product handbook](../README.md) · [Turn a completed game into personal questions](personal-review.md) · [Exchange an original lesson](lesson-packages.md)

## Task
<!-- doc: id=profile.use kind=task audience=player -->
<!-- relates: PROFILE-01 PROFILE-02 -->

Use **Lehre → Wiederholen und Profil** to find due decisions. After an independent success, wait for the next due date. A hint or missed goal restarts the shorter interval. Pause an item to remove it temporarily from the due list.

Before clearing a profile use **Privat sichern** with a fresh private destination. Verify the copy. **Profil löschen** applies to the active learning files. Check external backups separately.

## Functional specification

| ID | Starting point and action | Expected result |
| --- | --- | --- |
| PROFILE-01 | Repeat an early success, then miss a goal | Early repetition does not accelerate the schedule. A miss resets it to the following day. |
| PROFILE-02 | Back up and delete an active profile | Learning files have independent copies. An unrelated PGN survives and stays out of the backup. |

## Implementation
<!-- doc: id=profile.design kind=implementation audience=developer -->
<!-- relates: PROFILE-01 PROFILE-02 -->

PracticePlan tracks local calendar dates. TrainingSession distinguishes a new learning revision from a text edit. PracticeFiles handles a defined set of learning files. The backup is unencrypted.

[PracticeFiles.java](../../src/main/java/de/neitzel/nchess/PracticeFiles.java) · [PracticePlan.java](../../src/main/java/de/neitzel/nchess/PracticePlan.java) · [ProfileDialog.java](../../src/main/java/de/neitzel/nchess/ProfileDialog.java)

## Operations
<!-- doc: id=profile.run kind=troubleshooting audience=operator -->
<!-- relates: PROFILE-01 PROFILE-02 -->

Close the application before restoration. Preserve the current data, restore only the matching profile files to the active data directory, then check due items and suspended cards. See [backup and schedule](../../README.md#review-dates-and-privacy).

## Verification by rule

| Rule | Code | Evidence and limits |
| --- | --- | --- |
| PROFILE-01 | [PracticePlan.java](../../src/main/java/de/neitzel/nchess/PracticePlan.java) | [PracticePlanTest.java](../../src/test/java/de/neitzel/nchess/PracticePlanTest.java#L33) · The controlled calendar checks the due date and stage reset. |
| PROFILE-02 | [PracticeFiles.java](../../src/main/java/de/neitzel/nchess/PracticeFiles.java) | [PracticePlanTest.java](../../src/test/java/de/neitzel/nchess/PracticePlanTest.java#L74) · The test compares the copied bytes and verifies the remaining files. |

[Product handbook](../README.md)
