# Exchange an original lesson

[Product handbook](../README.md) · [Schedule reviews and protect progress](profile.md) · [Check the desktop installation](desktop.md)

## Task
<!-- doc: id=lesson-packages.use kind=task audience=player -->
<!-- relates: LESSON-01 LESSON-02 -->

In **Analyse** select the end of the teaching path. Choose **Lehre → Lernpaket erstellen oder öffnen**. Enter source and author details, course identity and the learning objectives. Preview the resulting lesson and verify the rights before exporting. Use a fresh directory.

Keep the three output files together. Open the copy before distributing it. Inspect the exercise from each intended side. The detailed instructions explain accepted answers and the printable worksheet.

## Functional specification

| ID | Starting point and action | Expected result |
| --- | --- | --- |
| LESSON-01 | Round-trip an original lesson with private source comments | The export contains the expected tasks without the private text and escapes worksheet markup. |
| LESSON-02 | An extra progress file or changed PGN appears in the package | Validation rejects the altered directory. |

## Implementation
<!-- doc: id=lesson-packages.design kind=implementation audience=developer -->
<!-- relates: LESSON-01 LESSON-02 -->

LessonPackage builds a restricted lesson from the chosen path and supplied metadata. The loader checks format, file set, replayable choices and consistency. The [authoring procedure](../../README.md#exchange-lessons-offline) explains the file and attribution requirements.

[LessonDialog.java](../../src/main/java/de/neitzel/nchess/LessonDialog.java) · [LessonPackage.java](../../src/main/java/de/neitzel/nchess/LessonPackage.java) · [TeachingGame.java](../../src/main/java/de/neitzel/nchess/TeachingGame.java)

## Operations
<!-- doc: id=lesson-packages.run kind=troubleshooting audience=operator -->
<!-- relates: LESSON-01 LESSON-02 -->

When a copy fails validation compare it with the original export, including line endings and unexpected files. Restore all three files from a known good copy. Keep personal progress and other material out of this directory.

## Verification by rule

| Rule | Code | Evidence and limits |
| --- | --- | --- |
| LESSON-01 | [LessonPackage.java](../../src/main/java/de/neitzel/nchess/LessonPackage.java) | [LessonPackageTest.java](../../src/test/java/de/neitzel/nchess/LessonPackageTest.java#L39) · The test compares the loaded package and worksheet content. |
| LESSON-02 | [LessonPackage.java](../../src/main/java/de/neitzel/nchess/LessonPackage.java) | [LessonPackageTest.java](../../src/test/java/de/neitzel/nchess/LessonPackageTest.java#L66) · The test changes metadata, PGN, worksheet and the file set. |

[Product handbook](../README.md)
