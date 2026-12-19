# Turn a completed game into personal questions

[Product handbook](../README.md) · [Check an endgame goal](endings.md) · [Schedule reviews and protect progress](profile.md)

## Task
<!-- doc: id=personal-review.use kind=task audience=player -->
<!-- relates: REVIEW-01 REVIEW-02 -->

Open **Lehre → Partie auswerten** for a finished game you may analyze. Choose your side and mark one to three decisions. Enter an alternative in international notation before running the comparison. Look for an actual refutation before interpreting a score difference as a mistake.

Open **Eigene Aufgaben öffnen** later to revisit the choices. Keep this material private. A missing elapsed time can indicate a missing clock boundary.

## Functional specification

| ID | Starting point and action | Expected result |
| --- | --- | --- |
| REVIEW-01 | Analyze a marked alternative with a mating refutation | The finding records the mate without editing the study annotation. |
| REVIEW-02 | Append to an unsupported version of the personal task file | The operation fails without overwriting the unknown format. |

## Implementation
<!-- doc: id=personal-review.design kind=implementation audience=developer -->
<!-- relates: REVIEW-01 REVIEW-02 -->

PersonalReview extracts decisions and local timing evidence. The internal search and legal checks produce a comparison. The exercises and their progress have separate files. The [personal review guide](../../README.md#review-your-own-completed-game) explains the scope.

[ReviewDialog.java](../../src/main/java/de/neitzel/nchess/ReviewDialog.java) · [ExercisePicker.java](../../src/main/java/de/neitzel/nchess/ExercisePicker.java) · [PersonalReview.java](../../src/main/java/de/neitzel/nchess/PersonalReview.java)

## Operations
<!-- doc: id=personal-review.run kind=troubleshooting audience=operator -->
<!-- relates: REVIEW-01 REVIEW-02 -->

On a read error retain the current `personal.tasks` file. Back up the entire profile before attempting recovery. A stored result tag is a declaration, so establish separately that a game has ended.

## Verification by rule

| Rule | Code | Evidence and limits |
| --- | --- | --- |
| REVIEW-01 | [PersonalReview.java](../../src/main/java/de/neitzel/nchess/PersonalReview.java) | [PersonalReviewTest.java](../../src/test/java/de/neitzel/nchess/PersonalReviewTest.java#L50) · The test checks the evidence and original comment. |
| REVIEW-02 | [PersonalReview.java](../../src/main/java/de/neitzel/nchess/PersonalReview.java) | [PersonalReviewTest.java](../../src/test/java/de/neitzel/nchess/PersonalReviewTest.java#L61) · The fixture checks the original text after refusal. |

[Product handbook](../README.md)
