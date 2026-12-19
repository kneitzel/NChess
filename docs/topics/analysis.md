# Interpret and retain a finding

[Product handbook](../README.md) · [Edit a study and recover work](study.md) · [Configure an engine and notation](settings.md)

## Task
<!-- doc: id=analysis.use kind=task audience=player -->
<!-- relates: EVAL-01 EVAL-02 -->

Select a study node. Use **Stellung** for this position or **Partie** for the game. Compare the candidate, score and continuation. Use **Stopp** to end a long calculation.

**Befund speichern** retains evidence. **Variante übernehmen** adds a playable line. A motif preview lets you inspect the sequence before adding anything. A mate score and a bounded evaluation have different meanings.

## Functional specification

| ID | Starting point and action | Expected result |
| --- | --- | --- |
| EVAL-01 | Move to another node before a queued finding arrives | The late result is discarded. |
| EVAL-02 | Analyze the main line and save evidence | Existing comments remain unchanged. |

## Implementation
<!-- doc: id=analysis.design kind=implementation audience=developer -->
<!-- relates: EVAL-01 EVAL-02 -->

AnalysisViewModel keys background results to the current path, selection and engine. The report can contain a score, bound or mate distance. VariationPreview maintains its own frames. Stored findings and the player's annotations have separate locations.

[AnalysisPane.java](../../src/main/java/de/neitzel/nchess/AnalysisPane.java) · [AnalysisText.java](../../src/main/java/de/neitzel/nchess/AnalysisText.java) · [VariationPreview.java](../../src/main/java/de/neitzel/nchess/VariationPreview.java)

## Operations
<!-- doc: id=analysis.run kind=troubleshooting audience=operator -->
<!-- relates: EVAL-01 EVAL-02 -->

If results vanish, check whether you moved to another node or changed engine. Reproduce with the built-in engine and a fixed position. Compare equivalent search conditions before interpreting score loss.

## Verification by rule

| Rule | Code | Evidence and limits |
| --- | --- | --- |
| EVAL-01 | [AnalysisViewModel.java](../../src/main/java/de/neitzel/nchess/AnalysisViewModel.java#L333) | [AnalysisViewModelTest.java](../../src/test/java/de/neitzel/nchess/AnalysisViewModelTest.java#L35) · The test checks the selected node and absence of an obsolete finding. |
| EVAL-02 | [AnalysisViewModel.java](../../src/main/java/de/neitzel/nchess/AnalysisViewModel.java#L190) | [AnalysisViewModelTest.java](../../src/test/java/de/neitzel/nchess/AnalysisViewModelTest.java#L53) · The test compares annotations before and after storing evidence. |

[Product handbook](../README.md)
