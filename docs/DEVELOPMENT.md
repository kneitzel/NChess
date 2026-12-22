# Developer guide

[All handbooks](README.md) · [Specification](SPECIFICATION.md) · [Verification](VERIFICATION.md)

Follow a change from the [product rules](SPECIFICATION.md) through the responsible classes to the [checks](VERIFICATION.md#verification-by-rule). The design notes after the appendix cover data flow, examples and limits.

## Contents

1. [Check the desktop installation](#check-the-desktop-installation)
2. [Configure an engine and notation](#configure-an-engine-and-notation)
3. [Schedule reviews and protect progress](#schedule-reviews-and-protect-progress)
4. [Start and finish a game](#start-and-finish-a-game)
5. [Move, rotate and mark the board](#move-rotate-and-mark-the-board)
6. [Read and pause a game clock](#read-and-pause-a-game-clock)
7. [Return to an earlier decision](#return-to-an-earlier-decision)
8. [Save and restore boundaries](#save-and-restore-boundaries)
9. [Cursor and timer](#cursor-and-timer)
10. [Move selection and jumps](#move-selection-and-jumps)
11. [Interruptions](#interruptions)
12. [Store games and import an optional download](#store-games-and-import-an-optional-download)
13. [Exchange games and variations](#exchange-games-and-variations)
14. [Set up a position](#set-up-a-position)
15. [Edit a study and recover work](#edit-a-study-and-recover-work)
16. [Interpret and retain a finding](#interpret-and-retain-a-finding)
17. [Find a position across documents](#find-a-position-across-documents)
18. [Turn a completed game into personal questions](#turn-a-completed-game-into-personal-questions)
19. [Explore opening names and observations](#explore-opening-names-and-observations)
20. [Exchange an original lesson](#exchange-an-original-lesson)
21. [Practise the Italian Game](#practise-the-italian-game)
22. [Review tactical exercises](#review-tactical-exercises)
23. [Check an endgame goal](#check-an-endgame-goal)
24. [Menu and window lifecycle](#menu-and-window-lifecycle)
25. [Catalogue and local documents](#catalogue-and-local-documents)
26. [Practice implementation and tests](#practice-implementation-and-tests)
27. [Reproducing the dictionary](#reproducing-the-dictionary)

## Check the desktop installation
<!-- doc: id=desktop.design kind=implementation audience=developer -->
<!-- relates: APP-01 APP-02 -->

The launcher starts JavaFX and loads the packaged modules. The POM selects NeitzelLib 1.0.12. A sibling library checkout can have a newer version. DesktopChecks drives the real scene and validates the loaded content.

[NChess.java](../src/main/java/de/neitzel/nchess/NChess.java) · [pom.xml](../pom.xml)

## Configure an engine and notation
<!-- doc: id=settings.design kind=implementation audience=developer -->
<!-- relates: PREF-01 PREF-02 -->

AppSettings persists choices and distinguishes missing executable paths. The view and game session replace engine work when the configuration changes. PieceNotation affects presentation.

[SettingsDialog.java](../src/main/java/de/neitzel/nchess/SettingsDialog.java) · [PieceNotation.java](../src/main/java/de/neitzel/nchess/PieceNotation.java) · [AppSettings.java](../src/main/java/de/neitzel/nchess/AppSettings.java)

## Schedule reviews and protect progress
<!-- doc: id=profile.design kind=implementation audience=developer -->
<!-- relates: PROFILE-01 PROFILE-02 -->

PracticePlan tracks local calendar dates. TrainingSession distinguishes a new learning revision from a text edit. PracticeFiles handles a defined set of learning files. The backup is unencrypted.

[PracticeFiles.java](../src/main/java/de/neitzel/nchess/PracticeFiles.java) · [PracticePlan.java](../src/main/java/de/neitzel/nchess/PracticePlan.java) · [ProfileDialog.java](../src/main/java/de/neitzel/nchess/ProfileDialog.java)

## Start and finish a game
<!-- doc: id=game.design kind=implementation audience=developer -->
<!-- relates: GAME-01 GAME-02 -->

MainView submits a validated setup to GameViewModel. LocalGameSession owns the move sequence, outcome and current computer turn. The board projects this state. Changing the board orientation does not change the side to move.

[NewGameDialog.java](../src/main/java/de/neitzel/nchess/NewGameDialog.java) · [GameSetup.java](../src/main/java/de/neitzel/nchess/GameSetup.java)

## Move, rotate and mark the board
<!-- doc: id=board.design kind=implementation audience=developer -->
<!-- relates: BOARD-01 BOARD-02 BOARD-03 -->

The chessfx board supplies input and renders the selected live or study position. Solid engine markings and temporary drawings have separate lifetimes. MainView applies the color theme. GameViewModel keeps orientation separate from position.

[MainView.java](../src/main/java/de/neitzel/nchess/MainView.java) · [NotationPane.java](../src/main/java/de/neitzel/nchess/NotationPane.java)

## Read and pause a game clock
<!-- doc: id=clock.design kind=implementation audience=developer -->
<!-- relates: TIME-01 TIME-02 -->

LocalGameSession samples the active clock when processing a move or timeout. GameViewModel exposes a snapshot. Replay timing and the live clock have distinct owners. See [the combined check](OPERATIONS.md#check-replay-and-about).

[GameSetup.java](../src/main/java/de/neitzel/nchess/GameSetup.java) · [MainView.java](../src/main/java/de/neitzel/nchess/MainView.java)

## Return to an earlier decision
<!-- doc: id=takeback.design kind=implementation audience=developer -->
<!-- relates: UNDO-01 UNDO-02 -->

TurnHistory records decision boundaries including time and whose turn it was. A partial decision may contain only the human move. Undo invalidates pending computer work. Redo restores recorded moves rather than asking a new search to reconstruct a completed reply.

[LocalGameSession.java](../src/main/java/de/neitzel/nchess/LocalGameSession.java) · [TurnHistory.java](../src/main/java/de/neitzel/nchess/TurnHistory.java)

## Save and restore boundaries
<!-- doc: id=checkpoints.flow kind=implementation audience=developer -->
<!-- relates: SAVE-01 SAVE-02 SAVE-03 -->

The [file chooser](../src/main/java/de/neitzel/nchess/MainView.java#L460-L484) dispatches to
[GameViewModel](../src/main/java/de/neitzel/nchess/GameViewModel.java#L273-L296). On successful load,
the view clears drawings and selects the first tab. Cancelling the file
chooser skips the file operation.

[GameCheckpoint](../src/main/java/de/neitzel/nchess/GameCheckpoint.java#L50-L81) writes schema 2 with
starting position, moves, setup, result, clock values and undo/redo history.
It writes a temporary file beside the target, requests atomic replacement
and removes the temporary file in a finally block.

The [reader](../src/main/java/de/neitzel/nchess/GameCheckpoint.java#L91-L120) supports schema 1 with
reconstructed history boundaries. [LocalGameSession](../src/main/java/de/neitzel/nchess/LocalGameSession.java#L99-L120)
checks the reconstructed game against clock and history before replacing
the current state. The restored clock starts paused.

```mermaid
flowchart LR
  View[MainView] --> VM[GameViewModel]
  VM --> File[GameCheckpoint]
  VM --> Session[LocalGameSession]
  Session --> History[TurnHistory]
  Session --> Clock[GameClock]
```

[Return to specification](USER_GUIDE.md#save-a-game)

## Cursor and timer
<!-- doc: id=replay.timer kind=implementation audience=developer -->
<!-- relates: REPLAY-02 REPLAY-03 REPLAY-04 REPLAY-06 -->

The [cursor](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/main/java/de/neitzel/nchess/GameViewModel.java#L348-L369) uses `-1` to follow the
latest position. If the game contains `n` half-moves, review positions
range from `0` (the initial board) to `n − 1`. A request at or beyond `n`
returns to the current position. This also handles a game that ended.

| Event | Cursor | Automatic advancement |
| --- | --- | --- |
| Start from current with moves | Go to zero | Schedule one delay |
| Resume in review | Keep the cursor | Schedule one delay |
| Change speed | Keep the cursor | Replace a pending delay with the new interval |
| Delay expires | Visit the next position | Schedule again only if still advancing |
| Pause | Keep the cursor | Cancel the delay |
| Seek | Visit the requested position | Cancel before browsing |
| Return to current or start another game | Follow the latest position | Cancel on a negative cursor |

[GamePlayback](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/main/java/de/neitzel/nchess/GamePlayback.java#L22-L91) runs on the JavaFX thread.
The cursor listener stops playback synchronously during the final step.
The second check inside `advance()` prevents the timer from being armed
again. [Starting a new game](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/main/java/de/neitzel/nchess/GameViewModel.java#L486-L493) also resets
the cursor. The [game clock control](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/main/java/de/neitzel/nchess/MainView.java#L493-L511) calls
[togglePause](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/main/java/de/neitzel/nchess/GameViewModel.java#L205-L221) independently.

## Move selection and jumps
<!-- doc: id=replay.selection kind=implementation audience=developer -->
<!-- relates: REPLAY-01 REPLAY-04 REPLAY-05 -->

[NotationRow](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/main/java/de/neitzel/nchess/NotationRow.java#L3-L30) pairs moves by turn. For a Black
start, the first row has `whitePly = 0` and the Black cell selects ply one.
[Row construction](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/main/java/de/neitzel/nchess/GameViewModel.java#L777-L817) uses the starting side
and the position's full-move number. The [selection listener](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/main/java/de/neitzel/nchess/NotationPane.java#L85-L134)
rejects number cells and absent moves. [Updating the highlight](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/main/java/de/neitzel/nchess/NotationPane.java#L151-L174)
suppresses feedback into the listener.

The [jump field](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/main/java/de/neitzel/nchess/NotationPane.java#L230-L263) pauses replay on focus
and submission. [GameViewModel.jump](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/main/java/de/neitzel/nchess/GameViewModel.java#L378-L394)
trims whitespace and accepts a positive decimal without leading zeroes,
optionally followed by one or three periods. It compares each position
**before** the move and displays the position **after** the match. A failed
lookup never calls `browse`. Editing the input clears the error indication.

## Interruptions
<!-- doc: id=replay.interruptions kind=implementation audience=developer -->
<!-- relates: REPLAY-04 ABOUT-01 -->

| Trigger | Code path |
| --- | --- |
| **Datei** or **Hilfe** starts showing | [Both menu callbacks](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/main/java/de/neitzel/nchess/MainView.java#L277-L284) call [pausePlayback](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/main/java/de/neitzel/nchess/NotationPane.java#L203-L206). The [About action](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/main/java/de/neitzel/nchess/MainView.java#L258-L276) runs separately. See [A2](VERIFICATION.md#menu-interruption). |
| Table press, practice menu or toolbar action | [Notation controls](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/main/java/de/neitzel/nchess/NotationPane.java#L70-L88) and [toolbar filters](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/main/java/de/neitzel/nchess/MainView.java#L243-L247) stop replay. |
| A nonempty drawing appears | [Board listener](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/main/java/de/neitzel/nchess/MainView.java#L83-L90) stops replay. |
| Switch from Notation to another tab | [Tab listener](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/main/java/de/neitzel/nchess/MainView.java#L118-L133) stops replay and suspends the local game. Returning leaves a suspended timed game paused. |

For the menu layout and window lifecycle, see the [About reference](#menu-and-window-lifecycle).

## Store games and import an optional download
<!-- doc: id=archive.design kind=implementation audience=developer -->
<!-- relates: ARCH-01 ARCH-02 -->

ArchiveActions separates document IO from the active tree. LichessImport handles a bounded interval and a retry deadline. The [download instructions](USER_GUIDE.md#optional-lichess-download) describe account, privacy and interruption limits.

[ArchiveActions.java](../src/main/java/de/neitzel/nchess/ArchiveActions.java) · [LichessDialog.java](../src/main/java/de/neitzel/nchess/LichessDialog.java) · [ArchiveDialog.java](../src/main/java/de/neitzel/nchess/ArchiveDialog.java)

## Exchange games and variations
<!-- doc: id=pgn.design kind=implementation audience=developer -->
<!-- relates: PGN-01 PGN-02 -->

ArchiveActions parses outside the UI thread and checks the study revision before presenting the selection. MainView chooses the tree for export. The underlying notation remains international even with localized piece initials on screen.

[ArchiveActions.java](../src/main/java/de/neitzel/nchess/ArchiveActions.java) · [PgnImportDialog.java](../src/main/java/de/neitzel/nchess/PgnImportDialog.java)

## Set up a position
<!-- doc: id=position.design kind=implementation audience=developer -->
<!-- relates: FEN-01 FEN-02 -->

The current study node or displayed game provides the source. PositionSetupDialog validates a complete draft. MainView builds a new game setup or a fresh study tree after acceptance.

[PositionSetupDialog.java](../src/main/java/de/neitzel/nchess/PositionSetupDialog.java) · [MainView.java](../src/main/java/de/neitzel/nchess/MainView.java)

## Edit a study and recover work
<!-- doc: id=study.design kind=implementation audience=developer -->
<!-- relates: STUDY-01 STUDY-02 -->

StudyViewModel keeps the selected node and revision in an independent variation tree. ArchiveActions writes a recovery snapshot through an ordered worker. Analysis and teaching tools consume the selection without editing the live position.

[StudyPane.java](../src/main/java/de/neitzel/nchess/StudyPane.java) · [AnnotationDialog.java](../src/main/java/de/neitzel/nchess/AnnotationDialog.java) · [ArchiveActions.java](../src/main/java/de/neitzel/nchess/ArchiveActions.java)

## Interpret and retain a finding
<!-- doc: id=analysis.design kind=implementation audience=developer -->
<!-- relates: EVAL-01 EVAL-02 -->

AnalysisViewModel keys background results to the current path, selection and engine. The report can contain a score, bound or mate distance. VariationPreview maintains its own frames. Stored findings and the player's annotations have separate locations.

[AnalysisPane.java](../src/main/java/de/neitzel/nchess/AnalysisPane.java) · [AnalysisText.java](../src/main/java/de/neitzel/nchess/AnalysisText.java) · [VariationPreview.java](../src/main/java/de/neitzel/nchess/VariationPreview.java)

## Find a position across documents
<!-- doc: id=search.design kind=implementation audience=developer -->
<!-- relates: FIND-01 FIND-02 -->

SearchDialog supplies the query position and filters to the library index. The dialog owns cancellation and presents the resulting hits. External collections get a fresh document identity on opening.

[SearchDialog.java](../src/main/java/de/neitzel/nchess/SearchDialog.java) · [ArchiveActions.java](../src/main/java/de/neitzel/nchess/ArchiveActions.java)

## Turn a completed game into personal questions
<!-- doc: id=personal-review.design kind=implementation audience=developer -->
<!-- relates: REVIEW-01 REVIEW-02 -->

PersonalReview extracts decisions and local timing evidence. The internal search and legal checks produce a comparison. The exercises and their progress have separate files. The [personal review guide](USER_GUIDE.md#review-your-own-completed-game) explains the scope.

[ReviewDialog.java](../src/main/java/de/neitzel/nchess/ReviewDialog.java) · [ExercisePicker.java](../src/main/java/de/neitzel/nchess/ExercisePicker.java) · [PersonalReview.java](../src/main/java/de/neitzel/nchess/PersonalReview.java)

## Explore opening names and observations
<!-- doc: id=openings.design kind=implementation audience=developer -->
<!-- relates: BOOK-01 BOOK-02 -->

A bundled name dictionary labels positions. A separate local book supplies observations to teaching and the internal opponent. The selection can use a small authorized PGN or a prepared index. See [the input formats](USER_GUIDE.md#exploring-openings-offline).

[KnowledgePane.java](../src/main/java/de/neitzel/nchess/KnowledgePane.java) · [StudyKnowledge.java](../src/main/java/de/neitzel/nchess/StudyKnowledge.java) · [LocalBook.java](../src/main/java/de/neitzel/nchess/LocalBook.java)

## Exchange an original lesson
<!-- doc: id=lesson-packages.design kind=implementation audience=developer -->
<!-- relates: LESSON-01 LESSON-02 -->

LessonPackage builds a restricted lesson from the chosen path and supplied metadata. The loader checks format, file set, replayable choices and consistency. The [authoring procedure](USER_GUIDE.md#exchange-lessons-offline) explains the file and attribution requirements.

[LessonDialog.java](../src/main/java/de/neitzel/nchess/LessonDialog.java) · [LessonPackage.java](../src/main/java/de/neitzel/nchess/LessonPackage.java) · [TeachingGame.java](../src/main/java/de/neitzel/nchess/TeachingGame.java)

## Practise the Italian Game
<!-- doc: id=italian.design kind=implementation audience=developer -->
<!-- relates: ITAL-01 ITAL-02 -->

The annotated lesson supplies a tree and six decision cards. TrainingSession tracks the selected question, first attempt and hint state for each side. The [lesson source and attribution](USER_GUIDE.md#italian-game-lesson) belong with any permitted redistribution.

[TrainerPane.java](../src/main/java/de/neitzel/nchess/TrainerPane.java) · [TrainingSession.java](../src/main/java/de/neitzel/nchess/TrainingSession.java)

## Review tactical exercises
<!-- doc: id=tactics.design kind=implementation audience=developer -->
<!-- relates: TACT-01 TACT-02 -->

Exercise checks the authored choices against legal moves and tactical motifs. TrainingSession stores local history and exclusions. A mating exercise can have several acceptable answers. [The lesson notes](USER_GUIDE.md#tactical-practice) identify the material.

[Exercise.java](../src/main/java/de/neitzel/nchess/Exercise.java) · [TrainingSession.java](../src/main/java/de/neitzel/nchess/TrainingSession.java)

## Check an endgame goal
<!-- doc: id=endings.design kind=implementation audience=developer -->
<!-- relates: END-01 END-02 -->

Exercise validates the supplied lines. TrainerPane reports the rule clock separately. Optional user-supplied local tablebase tools provide additional evidence for supported positions. See [the limits](USER_GUIDE.md#endgame-practice).

[TrainerPane.java](../src/main/java/de/neitzel/nchess/TrainerPane.java) · [Exercise.java](../src/main/java/de/neitzel/nchess/Exercise.java)

## Menu and window lifecycle
<!-- doc: id=about.lifecycle kind=implementation audience=developer -->
<!-- relates: ABOUT-01 ABOUT-02 REPLAY-04 -->

[MainView](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/main/java/de/neitzel/nchess/MainView.java#L258-L285) constructs **Datei** and **Hilfe** as
JavaFX menus in `#main-menu`. It requests system placement when `os.name`
starts with `Mac`. The [layout](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/main/java/de/neitzel/nchess/MainView.java#L137-L142) places the menu
bar above the toolbar. [File commands](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/main/java/de/neitzel/nchess/MainView.java#L337-L355) stay in
**Datei**. The browser callback comes from [JavaFX HostServices](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/main/java/de/neitzel/nchess/NChess.java#L72).

```mermaid
stateDiagram-v2
    [*] --> Closed
    Closed --> Loading : Select About
    Loading --> Visible : Catalogue and document index available
    Loading --> Closed : I/O error · show alert
    Visible --> Visible : Select About again · restore and focus
    Visible --> Visible : Choose document · show text or local error
    Visible --> Closed : Close or Escape · clear reference on hiding
```

Each main view holds at most one About window. Its [owned, non-modal stage](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/main/java/de/neitzel/nchess/AboutWindow.java#L53-L81)
retains its selected tab while open. The browser handler runs only on
[activation of an external link](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/main/java/de/neitzel/nchess/AboutWindow.java#L242-L252). A reported
launch failure changes the footer. Handing off a URL does not establish
whether the destination loaded.

**Clock and replay.** The [replay reference](#interruptions)
traces the menu callbacks separately from the About action.
[The desktop timer](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/main/java/de/neitzel/nchess/NChess.java#L89-L91) continues to sample the live game
every 150 ms. [GameViewModel](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/main/java/de/neitzel/nchess/GameViewModel.java#L195-L203) samples the
clock and checks expiration. The timer interval is a display and adjudication
interval, not a time deduction per tick. See the [clock implementation in
NeitzelLib 1.0.12](https://github.com/kneitzel/NeitzelLib/blob/ca50e94db84d0dd8ecd19c4752f8f31ebbcf869f/chess/src/main/java/de/neitzel/chess/game/GameClock.java).

## Catalogue and local documents
<!-- doc: id=about.catalogue kind=implementation audience=developer -->

The [Maven build](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/pom.xml#L85-L103) filters
[the version property](../src/main/filtered/nchess-build.properties),
packages the [UTF-8 catalogue](../src/main/resources/de/neitzel/nchess/credits.tsv)
as a resource and includes application notices under `META-INF`.
The catalogue at this revision has 19 data rows. The two project rows
supply the overview. The [credits tab](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/main/java/de/neitzel/nchess/AboutWindow.java#L114-L141)
groups the remaining 17 by their use.

| Input columns | Use |
| --- | --- |
| `id`, `group`, `name`, `version` | Stable lookup key, grouping and display. The long dash suppresses a version label. |
| `url`, `license`, `texts` | External HTTPS destination, label and ordered local paths. A single hyphen denotes an empty list. |
| `artifacts`, `resources` | Maven coordinates and associated source resources for verification. |
| `en`, `de` | English table description and German display description. |

[Loading](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/main/java/de/neitzel/nchess/Credits.java#L43-L88) rejects incomplete rows, invalid project
URLs, duplicate IDs, empty catalogues and unresolved build versions.
The [source checker](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/scripts/check-nchess-rights#L281-L359) performs
additional validation and generates the English tables. Its checks and the
runtime parser serve different purposes.

The [document index](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/main/java/de/neitzel/nchess/Credits.java#L119-L139) keeps the first label per
shared path, adds the English notices and enumerates available files below
the Java runtime's `legal` directory. A [license link](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/main/java/de/neitzel/nchess/AboutWindow.java#L216-L223)
selects the first associated path. The [viewer](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/main/java/de/neitzel/nchess/AboutWindow.java#L148-L182)
loads the selected text and resets the scroll position.

[Document lookup](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/main/java/de/neitzel/nchess/Credits.java#L147-L168) rejects traversal markers,
backslashes and absolute paths. For `legal/`, it resolves the real path
and checks that it stays inside the runtime's legal directory. For other
documents, it reads `META-INF` from the application code location with an
isolated loader. This prevents a library's identically named license from
being shown as the application's own license.

## Practice implementation and tests
<!-- doc: id=game.practice-code kind=implementation audience=developer,reviewer -->

See the [session](../src/main/java/de/neitzel/nchess/LocalGameSession.java),
[turn history](../src/main/java/de/neitzel/nchess/TurnHistory.java) and
[timed examples](../src/test/java/de/neitzel/nchess/TakebackTest.java).

## Reproducing the dictionary
<!-- doc: id=openings.rebuild kind=implementation audience=developer -->

Use the five unchanged original TSV files from the
[reviewed revision](https://github.com/lichess-org/chess-openings/tree/48a8c0e733facfdc9a3723fe882e51ec28014074).
From NChess with the sibling chess module built, run the
[offline generator](../scripts/BuildOpeningNames.java) against that directory.
It verifies each SHA-256 and replays each legal line. Compare a new output
file with the resource before considering any update.

```sh
java -cp ../NeitzelLib/chess/target/classes scripts/BuildOpeningNames.java "$tables" "$output"
cmp "$output" src/main/resources/de/neitzel/nchess/opening-names.book
```

See the [source selection](../src/main/java/de/neitzel/nchess/LocalBook.java),
[offline tests](../src/test/java/de/neitzel/nchess/LocalBookTest.java) and
[CC0 provenance](../THIRD-PARTY-NOTICES.md#distributed-components).

## Appendix

1. [Playing a local game in NChess · Worked example](#play--worked-example)
2. [Editing a game as a variation tree · Worked example](#study--worked-example)
3. [Connecting the NChess desktop workspace to the library · Worked example](#desktop--worked-example)
4. [Analyzing a position or a complete game in NChess · Worked example](#analysis--worked-example)
5. [Exploring openings and endgame lessons · Worked example](#knowledge--worked-example)
6. [Exchanging games and edited positions · Worked example](#interchange--worked-example)
7. [Configuring local data and external engines · Worked example](#settings--worked-example)
8. [Building and checking the offline application image · Worked example](#package--worked-example)
9. [Working through the bundled teaching game · Worked example](#teaching-game--worked-example)
10. [Sources accompanying desktop packages](../README.md#sources-accompanying-desktop-packages)

## Design notes

- [Analyzing a position or a complete game in NChess](#analyzing-a-position-or-a-complete-game-in-nchess)
- [Connecting the NChess desktop workspace to the library](#connecting-the-nchess-desktop-workspace-to-the-library)
- [Building and checking the offline application image](#building-and-checking-the-offline-application-image)
- [Mirrored endgame tasks](#mirrored-endgame-tasks)
- [Playing a local game in NChess](#playing-a-local-game-in-nchess)
- [Local practice](#local-practice)
- [Local teaching packages](#local-teaching-packages)
- [Exploring openings and endgame lessons](#exploring-openings-and-endgame-lessons)
- [Exchanging games and edited positions](#exchanging-games-and-edited-positions)
- [Local scheduling in the desktop client](#local-scheduling-in-the-desktop-client)
- [Automatic review and move numbers](#automatic-review-and-move-numbers)
- [Configuring local data and external engines](#configuring-local-data-and-external-engines)
- [Editing a game as a variation tree](#editing-a-game-as-a-variation-tree)
- [Working through the bundled teaching game](#working-through-the-bundled-teaching-game)
- [Restoring a human decision](#restoring-a-human-decision)

### How About NChess works overview

This reference describes [7259761](https://github.com/kneitzel/NChess/tree/725976148c7b2646aae9b52fc538a1eb50baf4d6).
The application owns the menus, the window and the report. JavaFX supplies
the controls, host browser integration and system clipboard. The chess
library owns the game clock and the opening data.

### How game replay works overview

At [7259761](https://github.com/kneitzel/NChess/tree/725976148c7b2646aae9b52fc538a1eb50baf4d6),
replay is a view of the existing local game. It needs no separate service,
engine, file format or copy of the position history.

### Runtime and build boundaries

```mermaid
flowchart TB
    subgraph Local["Desktop application"]
        M["MainView · Datei and Hilfe"] -->|About action| W["AboutWindow"]
        M -->|menu showing| P["NotationPane · pause replay"]
        W --> C["Credits"]
        C --> T["Packaged credits.tsv"]
        C --> V["Build version and opening dictionary"]
        C --> L["Application texts and Java runtime notices"]
    end
    W -->|activate external link| B["System browser"]
    W -->|copy summary| K["System clipboard"]
    subgraph Build["Source and build"]
        S["Source catalogue"] -->|package| T
        S --> G["Credits checker"]
        G -->|generate or compare| E["English acknowledgement tables"]
    end
    E -->|package notices| L
```

The checker runs during maintenance and verification. The desktop reads
packaged inputs and the installed Java runtime. It does not need a source
checkout, a web service or a running external engine to display About.

### Support report

[Credits.systemInfo](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/main/java/de/neitzel/nchess/Credits.java#L175-L188) assembles the report when
[the tab is built](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/main/java/de/neitzel/nchess/AboutWindow.java#L191-L207). The displayed summary
and copy action use that same string. An external executable name or analysis
finding appears in a separate local label. [Applying settings](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/main/java/de/neitzel/nchess/MainView.java#L292-L306)
updates the models without rebuilding an existing About window.

| Report field | Source |
| --- | --- |
| NChess and NeitzelLib | Filtered build version and library catalogue entry |
| Java, JavaFX and platform | Runtime version, vendor, JavaFX runtime property with catalogue fallback, OS name, version and architecture |
| **Spielgegner** and **Analyse** | Built-in engine label and an internal or generic external selection indicator |
| **Eröffnungsverzeichnis** | Bundled opening dictionary size and metadata version, or **nicht verfügbar** |

The external selection indicator describes configuration. It does not
confirm that an engine is installed, starts successfully or was queried.
The window writes no profile or game file. Copying hands the summary to
the operating system clipboard.

### Components and data flow

```mermaid
flowchart TD
    M["MainView · menus and tabs"] -->|pause| N["NotationPane · move table and controls"]
    N -->|start, pause, seek| P["GamePlayback · one FX delay"]
    N -->|numbered jump| G["GameViewModel · review cursor"]
    P -->|browse| G
    G -->|rows and selection| N
    S["LocalGameSession · played line and clock"] -->|positions, moves and time| G
    G -->|displayed position and markings| B["MainView · ChessBoard"]
```

<details>
<summary>Class relationships and the JavaFX timer</summary>

```mermaid
classDiagram
    MainView *-- NotationPane
    MainView *-- ChessBoard
    MainView --> GameViewModel
    NotationPane *-- GamePlayback
    NotationPane --> GameViewModel
    NotationPane --> NotationRow
    GamePlayback *-- PauseTransition
    GamePlayback --> GameViewModel
    GameViewModel *-- LocalGameSession
    GameViewModel --> NotationRow
    class GamePlayback {
        toggle()
        interval(double seconds)
        seek(int ply)
        pause()
        advance()
    }
    class GameViewModel {
        browse(int ply)
        jump(String text)
        displayedPly()
        plyCount()
    }
```

</details>

The [session and view model](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/main/java/de/neitzel/nchess/GameViewModel.java#L55-L93) keep the
live state separate from the selected position. [Publishing a snapshot](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/main/java/de/neitzel/nchess/GameViewModel.java#L819-L855)
chooses the board and last-move marker by displayed ply. It takes the clock
and result from the live session. It also disables input, undo and redo
while reviewing. A [computer reply](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/main/java/de/neitzel/nchess/GameViewModel.java#L559-L596) can
extend the line without moving a cursor on an earlier position.

## Analyzing a position or a complete game in NChess

[Application architecture](architecture.md)

### Analysis — Purpose and inputs

The Engine tab can examine the study cursor or follow the main line from the
root to its final position. It calls the shared candidate analyzer with a
depth and node allowance per candidate. Reports retain the position history,
engine identity, compared move and search settings.

### Analysis — Invariants and steps

```mermaid
sequenceDiagram
    participant UI
    participant Owner as Analysis view model
    participant Worker as Search worker
    UI->>Owner: Analyze current cursor or main line
    Owner->>Worker: Immutable position histories and search budget
    Worker-->>Owner: Ranked candidates and progress
    alt Request and cursor still match
        Owner-->>UI: Score, features, candidate arrow and curve
    else Cursor or document changed
        Owner-->>UI: Discard superseded work
    end
    opt User explicitly adopts a variant
        UI->>Owner: Insert the validated continuation
    end
```

```text
capture document ID, node ID, position history and played move
run candidate analysis away from the JavaFX thread
publish only results belonging to the current request
plot completed exact values relative to White
compare centipawn values only at equal depth and with exact bounds
insert a legal variation only when explicitly selected
```

### Analysis — Worked example
<!-- doc: id=analysis.example-analysis kind=example audience=developer -->

A +60 centipawn best move and a +20 centipawn played move at the same
completed depth yield a loss of 40 centipawns. If either score is a bound
or a mate value, the UI retains its own score notation and omits the
centipawn loss. For a Black-to-move node, +60 centipawns for the active side
appear as -0.60 pawns on the White-perspective curve.

### Analysis — Cost and limits

A batch runs one bounded comparison for each main-line position. The
turn indicator shows depth and the per-reply node allowance, and the
progress bar counts positions. Chart points use exact completed scores.
Large centipawn values are bounded for plotting and mate values are shown
at the edges. Hover over a point for the original score and click it to
navigate to its node. Preview arrows and saved engine evidence do not edit
handwritten comments. Adopting a principal variation creates one undoable
tree edit.

### Analysis — Implementation and verification

[Shared move analysis](https://github.com/kneitzel/NeitzelLib/blob/v1.0.12/chess/docs/candidate-analysis.md) · [Study editor](#editing-a-game-as-a-variation-tree) ·
[Engine evidence in the native format](https://github.com/kneitzel/NeitzelLib/blob/v1.0.12/chess/docs/game-archive.md)

NChess tests queue an obsolete worker response after moving the cursor,
collect a complete main-line batch, preserve handwritten comments and
explicitly adopt and undo a validated variation.

## Connecting the NChess desktop workspace to the library

[Application architecture](architecture.md)

### Desktop — Purpose and inputs

NChess is an independent Maven and JavaFX application. Its view model exposes
an immutable position and a display orientation. The view binds the reusable
board to those values and provides adjacent panes for notation and analysis.

### Desktop — Invariants and steps

```mermaid
flowchart LR
    Model[chess position and rules] --> ViewModel[NChess view model]
    ViewModel --> Board[chessfx board control]
    ViewModel --> View[NChess workspace views]
    View --> Action[Flip board]
    Action --> ViewModel
```

```text
build the app against the chess and chessfx versions pinned in pom.xml
create the view model with the library's standard initial position
bind the board to the position and orientation properties
allow the display orientation to change independently of the position
package the launcher together with its Java runtime and dependencies
```

### Desktop — Worked example
<!-- doc: id=desktop.example-desktop kind=example audience=developer -->

On launch, the board displays the initial chess position and “Weiß am Zug”.
“Brett drehen” puts Black's side at the bottom. The same position remains
active, and the turn indicator is unchanged.

### Desktop — Cost and limits

The view model publishes existing immutable snapshots. No search runs on
startup. JDK 25 and the pinned JavaFX version match the library baseline. The
local build produces the native application image for the host platform.

### Desktop — Implementation and verification

In the NChess checkout, `GameViewModelTest` verifies that the board flip
does not replace the position. Run the native launcher with `--smoke-test`
to verify that the packaged runtime opens and renders the 64 cells.

[Reusable board](https://github.com/kneitzel/NeitzelLib/blob/v1.0.12/chessfx/src/main/java/de/neitzel/chessfx/ChessBoard.java)

## Building and checking the offline application image

[Application architecture](architecture.md)

### Package — Purpose and inputs

NChess uses the normal Maven package phase to make a host-native
application image with JDK 25. The application and NeitzelLib JARs are on
the launcher class path. JavaFX base, graphics and controls are loaded from
the platform-specific modular JARs, through a module path relative to the
packaged application directory.

### Package — Invariants and steps

```mermaid
flowchart TD
    Build[Resolve pinned NeitzelLib artifacts and build NChess] --> Stage[Stage the app, libraries and notices]
    Stage --> Modules[Place only native JavaFX classifiers on their module path]
    Stage --> Java[Create bundled Java runtime using jpackage]
    Modules --> Launcher[Host-specific launcher]
    Java --> Launcher
    Launcher --> Check[Run locally without network]
    Check --> Roundtrip[Play a game and validate PGN and native study round-trip]
```

```text
resolve the platform dependencies during the build
stage runtime dependencies and corresponding notices
package the launcher with a local Java runtime and named JavaFX modules
start the built executable with --smoke-test in an offline environment
inspect the app resources, native classifiers and runtime legal notices
```

### Package — Worked example
<!-- doc: id=desktop.example-package kind=example audience=developer -->

On macOS, the built launcher is
`target/app/NChess.app/Contents/MacOS/NChess`. On Linux it is
`target/app/NChess/bin/NChess`. On Windows use
`target\app\NChess\NChess.exe` on a Windows build machine.
Pass `--smoke-test` to validate the real application window, play Fool's
Mate and open and export the original teaching game.

### Package — Cost and limits

Maven build resolution may use the network. The packaged executable needs
the target operating system's native display stack and has local chess
logic, original sample data and its own Java runtime. Larger data sets
and native engines can be configured locally. The platform image is built
separately on each OS. Automated headless JavaFX test runs can use a
virtual display on Linux.

### Package — Implementation and verification

[Desktop integration](#connecting-the-nchess-desktop-workspace-to-the-library) · [Native document](https://github.com/kneitzel/NeitzelLib/blob/v1.0.12/chess/docs/game-archive.md) ·
[PGN and FEN exchange](#exchanging-games-and-edited-positions)

NChess's `THIRD-PARTY-NOTICES.md` and bundled license directory describe
the packaged sources and original sample assets. The [desktop assessment](VERIFICATION.md#desktop) records the verified platforms and limits.

[JDK 25 packaging guide](https://docs.oracle.com/en/java/javase/25/jpackage/packaging-overview.html)

## Mirrored endgame tasks

[Executable checks](../src/test/java/de/neitzel/nchess/EndingExerciseTest.java)

The NChess deck stores separate positions for both learning colors.
Reflection changes rank r to 9 − r, swaps colors and keeps the file.
For example, the Lucena move c2–c4 becomes c7–c5. Each side is validated
independently. For the Philidor defense, first advance the pawn and let
the defender move. Preserve the path to the exact reference board.

```mermaid
flowchart TD
    Board[Initial board with counters] --> Reference{Evidence for this exact rook position?}
    Reference -->|No| Reject[Do not certify the outcome]
    Reference -->|Yes| Replay[Match prefix and proposed continuation to evidence]
    Replay --> Decision[Offer the decision after the prefix]
    Decision --> Probe[Optional local probe on explicit request]
    Probe --> Version{Still the same displayed step?}
    Version -->|Yes| Show[Show clock and probe result separately]
    Version -->|No| Ignore[Discard stale answer]
```

```text
match the normalized reference, including its half-move clock
require the defender's prefix, expected move and example reply to agree
display claim information using the current position
allow local table queries only if both paths were configured
```

Cost is linear in the short reference line plus legal move generation.
Changing a rook square may preserve a pattern while invalidating the proof.
See [RookEndgame](https://github.com/kneitzel/NeitzelLib/blob/v1.0.12/chess/src/main/java/de/neitzel/chess/endgame/RookEndgame.java),
[RookEndgameTest](https://github.com/kneitzel/NeitzelLib/blob/v1.0.12/chess/src/test/java/de/neitzel/chess/endgame/RookEndgameTest.java),
[local probing](https://github.com/kneitzel/NeitzelLib/blob/v1.0.12/chess/docs/syzygy.md) and NChess `EndingExerciseTest`. The latter
checks every card, both colors, a shifted rook and 99, 100 and 150 plies.

## Playing a local game in NChess

[Application architecture](architecture.md)

### Play — Purpose and inputs

NChess uses the library's `Game` to play a standard game from the initial
position or a validated FEN. Two local players can share the board. Against the
built-in engine, the human chooses a color and a search level. The level
defines a maximum depth and node budget for repeatable computer turns.
In the archived unkernel browser experiment, each built-in move search
also had a four-second time budget. A shorter remaining game clock took
precedence.

### Play — Invariants and steps

```mermaid
sequenceDiagram
    participant UI as JavaFX owner
    participant Game as Local game and history
    participant Worker as Search worker
    UI->>Game: Request a legal human move
    Game-->>UI: Publish position, notation and result
    opt Live computer turn
        UI->>Game: Retain a unique request with the position path
        UI->>Worker: Search the immutable request within budget
        loop While searching
            Worker-->>UI: Publish the latest completed depth, nodes and variation
            UI->>UI: Sample the latest update and elapsed time for the status line
        end
        Worker-->>UI: Queue search report on the FX thread
        UI->>Game: Apply only if this exact request is still current
        Game-->>UI: Publish the accepted move or draw action
    end
```

```text
validate a move for the current player using the core game
stop accepting moves after adjudication
if the computer is to move, freeze the path and its search limits
search on a worker and post the report back to the game owner
check request identity and play its legal result or valid draw claim
publish the new position and append new notation rows
```

Resignation, draw agreement and draw claims use the game's existing rule
methods. An announced move that justifies a claim is checked against the
known history and remains outside the recorded move sequence.

### Play — Worked example
<!-- doc: id=game.example-play kind=example audience=developer -->

In hotseat mode, `1. f3 e5 2. g4 Qh4#` ends the game with Black winning
by checkmate and locks board input. In the FEN
`7k/8/5KQ1/8/8/8/8/8 w - - 0 1`, selecting Black as the human lets the
computer finish with `Qg7#`. Restarting during calculation creates a new
request even if the new game starts with the same FEN.

### Play — Cost and limits

The UI reuses the known position history and notation. Search runs independently
of JavaFX. Restart and resignation interrupt the worker and invalidate its
request before any queued result can enter the new game. Current presets
use depth 2 with 1,500 nodes, depth 4 with 12,000 nodes, or depth 6 with
48,000 nodes. Draw agreement is available for two local players.
When the time budget expires, the engine uses the last completed
iteration. Before the first completed depth, it uses the legal reserve move.
The status line reports the limit that ended the search and the total nodes
in the final report.

### Play — Implementation and verification

[Game history and rules](https://github.com/kneitzel/NeitzelLib/blob/v1.0.12/chess/docs/game-history.md) · [Search budgets](https://github.com/kneitzel/NeitzelLib/blob/v1.0.12/chess/docs/iterative-search.md) ·
[Board move requests](https://github.com/kneitzel/NeitzelLib/blob/v1.0.12/chess/docs/javafx-input.md)

The NChess headless session tests cover both playing modes, automatic and
claimed results, reproducible node limits and a late reply from an identical
starting position. A simulated browser time limit verifies that the
session accepts a legal reply even without a game clock. The packaged desktop smoke check plays `1. e4` using
the application view model and checks both notation and the last-move mark.

## Local practice

[Executable checks](../src/test/java/de/neitzel/nchess/TrainingSessionTest.java)

The desktop trainer loads the reviewed lesson, keeping its exercise position
separate from any open game. On a learner move, remember the first attempt,
assess it and show the example reply if present. Untaught but illustrated
lines keep their neutral label. Free play changes only the exercise board.

```mermaid
flowchart LR
    Question --> Hint --> Question
    Question --> Attempt --> Feedback
    Feedback --> Explore --> Retry
    Feedback --> Retry --> Question
    Feedback --> Next[Next question]
```

```text
identify the card by publisher, course, objective, revision, legal key and sorted choices
on retry or restart restore the decision, hint count and first attempt
on next advance within the selected color and start a fresh round
persist local progress by writing and atomically renaming a sibling file
```

For example, after 3...Nd4, trying 4.Nxe5 shows 4...Qg5. Returning from
free play keeps 4.Nxe5 as the first attempt. NChess
`TrainingSessionTest.resumes` verifies this sequence with a temporary
profile. The six-question deck uses a linear scan for each selection.
Profile rewrites cost linear time in stored bytes. Only one application
instance should use a given profile. The profile cannot restore a free-play
line and is never a course export.

## Local teaching packages

[Executable checks](../src/test/java/de/neitzel/nchess/LessonPackageTest.java)

The desktop class `LessonPackage` creates a strict, single-source subset
of study data. Choose one variation and specify the ply before each
decision. The canonical PGN contains only the requested paths and the
freshly annotated solutions. Input headers, original annotations,
personal progress and account details are outside the projection.

```mermaid
flowchart TD
    Path[Original move paths and authored questions] --> Verify[Validate routes and all legal answers]
    Verify --> Rebuild[Rebuild annotated PGN and static worksheet]
    Rebuild --> Match{Received files match exactly?}
    Match -->|No| Reject[Do not import]
    Match -->|Yes| Local[Confirm permission for private practice]
    Local --> Check{Separate evidence for this exact edition?}
    Check -->|No| Stop[No re-export or printing]
    Check -->|Yes| Write[Write fresh directory and verify round trip]
```

```text
restrict names and size, reject links, extra files and unsupported versions
read UTF-8 companion, require one consistent attribution per task
replay UCI paths, verify mover and solutions, generate a clean variation tree
compare deterministic PGN, SHA-256, canonical metadata and escaped HTML
allow private practice only after authorization
re-export only after separate permission and exact digest confirmation
```

For the path e4 e5 the learner is White. The answer g1f3 becomes Nf3.
Changing the side to Black or the answer to g1g5 invalidates the package.
A lawful file can still be unsuitable for redistribution. A digest only
binds bytes. It cannot prove who the author is. The desktop
`LessonPackageTest` exercises altered files and a complete exchange.

Runtime includes legal generation along each supplied path. Space is
bounded by the three size-limited files and the reconstructed tree. A
package holds at most 50 questions with up to 200 prior plies and 20
answers per question. PGN tags and SAN are described in the
[study handbook](USER_GUIDE.md#edit-a-study-and-recover-work).

## Exploring openings and endgame lessons

[Application architecture](architecture.md)

### Knowledge — Purpose and inputs

NChess queries the opening index with the selected position and known path.
The offline dictionary has 3,865 named positions, independent of the selected
observations. The four original illustrative games have synthetic outcomes.
A local book or PGN replaces these counts and may supply additional labels. Endgame lessons present geometric heuristics, verified reference
positions, exact elementary mates and optional Syzygy values.

### Knowledge — Invariants and steps

```mermaid
flowchart TD
    Cursor[Current study node and history] --> Book[Read position index and opening name]
    Cursor --> Endgame[Check material and available endgame sources]
    Book --> Counts[Show legal candidates and observation counts]
    Endgame --> Proof[Show evidence type and related logical squares]
    Counts --> Adopt[Insert a chosen candidate as a study variation]
    Proof --> Replay[Replay legal evidence without editing the study]
```

```text
use the verified selection or the clearly labeled illustrative book
look up names independently of counts, showing the distance to the match
filter position-index candidates through legal moves
label counts, heuristic patterns, verified endings and table values separately
use the appropriate verified move list for the teaching preview
```

### Knowledge — Worked example
<!-- doc: id=openings.example-knowledge kind=example audience=developer -->

After `1. e4 c5`, the sample book identifies B20, Sicilian Defense, and
offers `Nf3` and `Nc3` as observed moves. The user can add either to the
tree. Open a pawn opposition FEN to see its marked key squares and finite
search continuation. The Lucena reference in the rook-endgame chapter
plays a bridge-building line. A three-piece queen mate displays its exact
mate distance and step motivations. Syzygy keeps the WDL class and DTZ
magnitude separately.

### Knowledge — Switching a local file safely

The settings editor prepares a candidate on a worker before changing
preferences. The current snapshot stays usable during the check.

```mermaid
flowchart TD
    Select[Select local index or PGN] --> Hash[Hash the selected file]
    Hash --> Check{Expected digest matches or empty?}
    Check -->|No| Keep[Keep previous settings]
    Check -->|Yes| Same{Same loaded path and digest?}
    Same -->|Yes| Save[Save preferences atomically]
    Same -->|No| Load[Parse and hash the same stream]
    Load --> Valid{Nonempty valid data and same digest?}
    Valid -->|No| Keep
    Valid -->|Yes| Save
    Save -->|Failure| Keep
    Save -->|Success| Publish[Share snapshot between play and study]
```

```text
hash file and check the optional pin
reuse an active matching snapshot or decode while verifying the observed digest
for PGN count the first twelve plies of finished games from the normal start
only after successful validation save path and digest together
publish the prepared settings only if the atomic save succeeds
```

For example, after a book is replaced at the same path the previously
saved digest fails. Supplying the new trusted digest or clearing the field
starts a new selection. A second change during parsing fails the second
digest check. An unpinned first import cannot authenticate its origin.
In a PGN each game record counts separately, even if the file repeats it.

### Knowledge — Cost and limits

Book retrieval is by normalized position. The learning view computes
lessons away from the JavaFX thread and rejects stale results. A missing
external book falls back to the built-in illustrative data. Missing table
files leave regular play and analysis available. The dictionary loads once.
A selected version loads on first use after restart and is shared by
both consumers. Explicitly saving settings checks the file again.
Hashing is linear in file bytes. Decoding also validates keys and moves.
The snapshot holds all distinct keys, names and candidates. A switch
can briefly require memory for both versions. PGN processing replays
the entire main line and variations even though only early main-line
moves count. Very large corpora should be aggregated offline.

### Knowledge — Implementation and verification

[Rebuild the illustrative book](https://github.com/kneitzel/NeitzelLib/blob/v1.0.12/chess/src/main/java/de/neitzel/chess/opening/TeachingOpenings.java) ·
[Original bundled samples](https://github.com/kneitzel/NeitzelLib/blob/v1.0.12/chess/src/main/resources/de/neitzel/chess/opening/teaching-openings.pgn) ·
[Pawn endings](https://github.com/kneitzel/NeitzelLib/blob/v1.0.12/chess/docs/pawn-endgames.md) · [Rook endings](https://github.com/kneitzel/NeitzelLib/blob/v1.0.12/chess/docs/rook-endgames.md) ·
[Elementary mate](https://github.com/kneitzel/NeitzelLib/blob/v1.0.12/chess/docs/elementary-mate.md) · [Syzygy](https://github.com/kneitzel/NeitzelLib/blob/v1.0.12/chess/docs/syzygy.md)

From a built NeitzelLib checkout, rebuild the deployment-neutral book with
`java -cp chess/target/classes de.neitzel.chess.opening.TeachingOpenings /tmp/teaching-book.tsv`.
The original illustrative PGN uses the NeitzelLib MIT license. The small
set of ECO labels follows the Lichess opening-name reference.

[Lichess opening names and license](https://github.com/lichess-org/chess-openings)

## Exchanging games and edited positions

[Application architecture](architecture.md)

### Interchange — Purpose and inputs

NChess reads PGN games from UTF-8 files or the text clipboard. PGN exports
include tags, legal move order, recursive variations, comments and glyphs
that the standard can represent. Native documents also retain local IDs,
clock snapshots and saved analysis evidence. FEN transfers one position
with all six standard fields.

### Interchange — Invariants and steps

```mermaid
flowchart TD
    Input[PGN file or clipboard text] --> Decode[Read one game at a time]
    Decode --> Valid[Collect valid documents]
    Decode --> Problem[Report damaged game and continue at a recognizable boundary]
    Valid --> Choose[User selects a game]
    Choose --> Open[Open independent study]
    Draft[Edit individual pieces and FEN fields] --> Validate[Validate complete snapshot with core FEN parser]
    Validate -->|Valid| Target[Open study or start a new local game]
    Validate -->|Invalid| Keep[Keep draft and opened game]
```

```text
parse PGN records independently
on a damaged record, report its token and resume at a visible boundary
open a selected game only after validating its full tree
construct the placement and five remaining draft fields
parse the resulting FEN before substituting the current position
```

### Interchange — Worked example
<!-- doc: id=pgn.example-interchange kind=example audience=developer -->

A valid opening followed by an illegal `1. e5` game and another valid game
produces two selectable results and one diagnostic. A candidate FEN with
en passant on `d6` after Black moved its `d`-pawn two squares requires a
half-move clock of zero. Leaving the clock at one keeps the position editor
open so the fields can be corrected.

### Interchange — Cost and limits

The tolerant scanner uses the same SAN and recursive-variation parser as
strict import. It can recover at a game result marker or a new recognizable
tag block. A malformed lexical token that consumes the rest of the file,
such as an unclosed brace comment, can prevent recovery of later games.
PGN output rejects a comment character that cannot be represented safely.
Use the native format for arbitrary local comments and analysis data.

### Interchange — Implementation and verification

[PGN parser and recovery](https://github.com/kneitzel/NeitzelLib/blob/v1.0.12/chess/src/main/java/de/neitzel/chess/study/Pgn.java) ·
[Recovery fixtures](https://github.com/kneitzel/NeitzelLib/blob/v1.0.12/chess/src/test/java/de/neitzel/chess/study/PgnRecoveryTest.java) ·
[FEN checks](https://github.com/kneitzel/NeitzelLib/blob/v1.0.12/chess/docs/fen.md) · [Native document](https://github.com/kneitzel/NeitzelLib/blob/v1.0.12/chess/docs/game-archive.md)

NChess tests reimport an exported annotated nested variation and verify all
position-editing fields, including rejection of inconsistent en passant data.

## Local scheduling in the desktop client

[Executable checks](../src/test/java/de/neitzel/nchess/PracticePlanTest.java)

The client owns the calendar and private files. A progress key includes
the rule position, learner, objective revision and sorted answer set.
Course prose and move order do not affect it.

```mermaid
flowchart TD
    Start[Select active unique objectives due today] --> Hint{First event}
    Hint -->|Help or missed objective| Reset[Stage zero and tomorrow]
    Hint -->|Independent match| Due{Already due?}
    Due -->|Yes| Step[Advance to 3 then 7 then 21 days]
    Due -->|No| Keep[Keep scheduled date]
    Step --> Persist[Atomically replace profile]
    Reset --> Persist
```

```text
for each unique active key read the local due date or today
leave a paused key untouched until resumed
count only the first scored event in one attempt
after a failed or assisted attempt set stage zero and add one calendar day
otherwise advance a due key one stage up to three
```

A free solution on 14 December is due on 17 December. Another free
solution on that day is due on 24 December. Help on the 24th schedules
25 December. The calendar uses local dates even across daylight saving
changes. A deck pass takes linear time in the number of bounded-size
cards and storage proportional to distinct keys. No cross-device
synchronization is assumed. The desktop implementation is in
`de.neitzel.nchess.PracticePlan` and `TrainingSession`, tested by
`PracticePlanTest` with injected clocks.

## Automatic review and move numbers

[Executable checks](../src/test/java/de/neitzel/nchess/NavigationTest.java)

A player can replay earlier positions while a computer reply is pending.
Keep the display cursor separate from the live game. The cursor is either
live or an index into the played positions, with zero at the root. The
playback delay runs on the JavaFX thread independently of the game clock.

```mermaid
flowchart TD
    Play[Start with a nonempty line] --> Live{Following live game?}
    Live -->|Yes| Root[Show root]
    Live -->|No| Wait[Schedule one delay]
    Root --> Wait
    Wait -->|New speed| Wait
    Wait -->|Pause| Stop[Cancel timer and keep cursor]
    Wait -->|Manual navigation| Seek[Cancel timer and visit target]
    Wait -->|Delay elapsed| Next{Next ply is live?}
    Next -->|No| Step[Show next position]
    Step --> Wait
    Next -->|Yes| End[Stop and follow live play]
```

```text
on start from live: display the root
on start or resume: arm one delay for the chosen interval
on tick while playing: advance by one ply and rearm only if still reviewing
on jump: stop playback and match the fullmove number and optional side
         against each position before its move, then show the position after it
on pause, game replacement or departure from notation: cancel the delay
```

For a game starting with Black to move on turn 42, entering `42...`
displays the first recorded move. Entering `42.` leaves the cursor in
place because White's move is absent. A bare `42` selects the first
recorded move of that turn. At two seconds per half-move, the following
tick after resuming shows White's 43rd move. Reviewing never grants
increments, calls the move handler or changes the PGN.

### Timing and checks

Cursor navigation operates on immutable positions. It does not update the clock.
Numbered jumps scan at most n positions. The timer keeps a single pending
callback. Each display update also reads the session's immutable snapshots.
Review speed is a display preference, independent of recorded thinking time.

NChess uses `GamePlayback` and `GameViewModel.jump` for review.
`NavigationTest` verifies the black-start example and unchanged PGN.
`DesktopChecks.verifyPlayback` exercises the packaged controls.

## Configuring local data and external engines

[Application architecture](architecture.md)

### Settings — Purpose and inputs

NChess stores local playing defaults, the board orientation and theme, an
optional opening book, a Fathom binary and Syzygy directory, and a selected
external UCI engine. A preferences file in the application data directory
restores the same choices at the next launch. An empty engine path selects
the reference engine.

### Settings — Invariants and steps

```mermaid
flowchart TD
    Form[Read complete settings dialog] --> Store[Atomically write preferences]
    Store --> Change{Search resources changed?}
    Change -->|No| Display[Keep the live search and refresh display]
    Change -->|Yes| Cancel[Cancel and invalidate the old search]
    Cancel --> Request[Capture new source and options for each request]
    Request --> UCI{External engine configured and usable}
    UCI -->|Yes| Negotiate[Negotiate option names, types and bounds]
    Negotiate --> Search[Search with provided request limits]
    UCI -->|No or failed| Local[Use valid book, table or built-in search]
    Search --> Apply[Apply only the current legal answer]
    Local --> Apply
```

```text
save the validated settings before changing the active configuration
invalidate the active request only when its engine or resources change
on external startup, apply only advertised options with valid values
preserve compatibility by negotiating MultiPV separately
when external lookup fails, use the internal engine with the remaining time
```

### Settings — Worked example
<!-- doc: id=settings.example-settings kind=example audience=developer -->

A setting of `Hash=32` applies when the external engine declares a spin
option named “Hash” whose range includes 32. A renamed executable displays
a notice in the application. In Settings, “Integrierte Engine nutzen”
clears the engine path. The current game remains in place and the new
engine uses its own request.

The optional `notation` and `reducedMotion` fields default to international
initials and a visible drag preview. The high-contrast palette is a third
board theme. German piece letters apply to individual SAN tokens in the
presentation. For example, `bxa8=Q+` appears as `bxa8=D+`. Comments,
PGN, UCI, saved moves and the promotion keys retain their original text.

### Settings — Cost and limits

Preferences are small and local. The UCI process starts per request and
supports bounded search and cancellation. Configured boolean, numeric,
combo and text options are limited to declarations received in the
handshake. From the active position the reference game can choose a book
move, consult installed tablebases or search; the study preserves its
actual engine identification and omits unavailable feature terms.

### Settings — Implementation and verification

[UCI client and supported settings](https://github.com/kneitzel/NeitzelLib/blob/v1.0.12/chess/src/main/java/de/neitzel/chess/uci/ExternalUciEngine.java) ·
[Opening book selection](https://github.com/kneitzel/NeitzelLib/blob/v1.0.12/chess/docs/book-selection.md) · [Local Syzygy](https://github.com/kneitzel/NeitzelLib/blob/v1.0.12/chess/docs/syzygy.md)

Tests reopen saved settings after a simulated missing engine, verify
option negotiation with a separate JVM and reject old moves after a
configuration change.

## Editing a game as a variation tree

[Application architecture](architecture.md)

### Study — Purpose and inputs

NChess has a live game and an independent study document. When it first opens
the study, it copies the known played line. A study cursor is a stable node ID.
The board, notation and comment panels show the same selected node and its path.

### Study — Invariants and steps

```mermaid
flowchart TD
    Live[Live game chronology] --> Copy[Copy known moves into the study on entry]
    Copy --> Study[Independent variation editor]
    Tree[Tree navigation] --> Cursor[Select stable node ID]
    Study --> Cursor
    Cursor --> View[Show node position, SAN path and comments]
    View --> Play[Play a legal move on the study board]
    Play --> Study
    View --> Edit[Annotate, promote, delete, undo or redo]
    Edit --> Study
```

```text
choose a node by ID and read its path
show the position and annotations from the same document snapshot
on a study-board move, select the existing child or add a new legal child
apply annotations to the active ID and preserve other paths
after undo or redo, keep the same ID if it survives
otherwise select its nearest surviving ancestor
```

### Study — Worked example
<!-- doc: id=study.example-study kind=example audience=developer -->

Open a game containing `1. e4 e5 2. Nf3` in the analysis tab. Go back to
`1. e4` and play `c5` on the board to create a different Black response.
After `1... c5`, add both `2. Nf3` and `2. c3`. Select `2. c3`, add a
comment and `$1`, then make it the main continuation after `1... c5`.
Deleting the branch and undoing the edit restores the same node ID and its
annotations. The live game still contains the original moves.

### Study — Cost and limits

A navigation step reads only the selected ancestry. An edit obtains a fresh
tree snapshot and rebuilds the visible tree items while restoring expansion
and cursor state. Tree traversal is iterative. Comments before and after the
move and PGN glyphs are stored on the node. Entering the independent study
pauses live time and invalidates pending computer work.

### Study — Implementation and verification

[Variation tree and stable IDs](https://github.com/kneitzel/NeitzelLib/blob/v1.0.12/chess/docs/variation-tree.md) ·
[Reversible editing](https://github.com/kneitzel/NeitzelLib/blob/v1.0.12/chess/docs/variation-editing.md) · [Local play](#playing-a-local-game-in-nchess)

The NChess headless tests exercise nested editing and validate that the
live path remains unchanged. Its native smoke check edits in analysis mode,
verifies the corresponding board marker and switches back to the paused game.

### Study — Recovery copies

NChess saves recovery copies after a short editing pause and before closing
a changed study. It offers explicit recovery so an existing live or study
document can remain in place while the user decides. The default local
data directory is `~/.nchess`. `-Dnchess.dataDir` overrides it.

## Working through the bundled teaching game

[Application architecture](architecture.md)

### Teaching game — Purpose and inputs

The original NChess teaching game demonstrates the path from an opening
index to an annotated tree and a verified elementary ending. It contains
a constructed legal move sequence and editorial comments. Its positions
serve as a guided demonstration of the algorithms.

### Teaching game — Invariants and steps

```mermaid
flowchart LR
    Build[Rebuild the four-game illustrative opening index] --> Open[Open the bundled teaching PGN]
    Open --> Opening[After e4 and c5 identify B20]
    Opening --> Fork[Replay the knight fork and a legal defense]
    Fork --> Endgame[At rook versus king replay the exact mate]
    Endgame --> Export[Export PGN and save a native document]
    Export --> Reopen[Reopen and compare all variants and annotations]
```

```text
use the Lehre tab at the node after 1... c5
open the nested branch 1... e5 and its second-move alternatives
at 11.Nxg6, replay 11... fxg6 as a defense to the apparent fork
after 34.Rxb6, read the three-piece rook-mate distance and step through the plan
save or export the annotated tree and reopen it
```

### Teaching game — Worked example
<!-- doc: id=study.example-teaching-game kind=example audience=developer -->

In NChess choose “Datei” and “Lehrpartie öffnen.” The branch after
`1. e4` contains both `1... c5` and `1... e5`. The latter branches at
White's second move into `Nf3` and `Bc4`. At `11. Nxg6` the knight
attacks a bishop and a rook, and `11... fxg6` removes the attacker.
The main line later enters the exact K+R versus K model at the position
`8/4k3/1R6/8/8/8/8/5K2 b - - 0 34`. The verified distance there is 26
half-moves with optimal play. The included line ends with `47. Ra6#`.

### Teaching game — Cost and limits

The sample runs without a downloaded database or external engine. The
illustrative book counts represent synthetic results, and the teaching
game uses its own constructed moves and notes. Native game documents keep
cursor identity and application-specific evidence in addition to the
standard PGN content.

### Teaching game — Implementation and verification

[Rebuild the opening book](#exploring-openings-and-endgame-lessons) · [Tactical evidence](https://github.com/kneitzel/NeitzelLib/blob/v1.0.12/chess/docs/tactical-motifs.md) ·
[Elementary mate oracle](https://github.com/kneitzel/NeitzelLib/blob/v1.0.12/chess/docs/elementary-mate.md) · [Archive file format](https://github.com/kneitzel/NeitzelLib/blob/v1.0.12/chess/docs/game-archive.md)

The NChess launcher validates the demonstration when invoked with
`--smoke-test`. Its headless test exercises the same PGN import, position
history, book, tactic, endgame and native document operations.

## Restoring a human decision

[Executable checks](../src/test/java/de/neitzel/nchess/TakebackTest.java)

The time shown when a player asks to undo a move can include part of a
later turn. Subtracting the increment cannot recover the thinking time.
Keep two readings for different purposes. Capture `transitionSnapshot()`
immediately after starting the game and after each committed move. This
reads the balances at the transition even if the UI takes time to refresh.
Use `snapshot()` when undo is requested to record the exact time to restore
on redo. Store paused copies of both readings.

The session needs the initial position, legal moves, human color and the
earliest ply with reliable times. A ply is one move by one side. The
decision boundary follows the side to move even if Black started.

```mermaid
flowchart TD
    Action[Undo or redo in a live computer game] --> Flag{Active clock expired?}
    Flag -->|Yes| End[Keep the moves and score the flag]
    Flag -->|No| Request{Action}
    Request -->|Undo| Target{Whose turn?}
    Target -->|Computer| One[Go back one ply]
    Target -->|Human| Two[Go back two plies]
    One --> Known{Turn start known?}
    Two --> Known
    Known -->|No| Keep[Leave game unchanged]
    Known -->|Yes| Push[Save removed moves and current balances]
    Request -->|Redo| Pending{Saved decision available?}
    Pending -->|No| Keep
    Pending -->|Yes| Pop[Append saved moves and use saved balances]
    Push --> Start[Read balances at the target turn start]
    Start --> Replay[Replay legal line and retire old search]
    Pop --> Replay
    Replay --> Pause[Restore both clocks paused]
```

```text
undo:
    target = played plies - (1 if computer to move else 2)
    require target at or after earliest known ply
    read both balances once and adjudicate an expired clock first
    push (moves after target, paused reading)
    rebuild game through target and install the saved turn start
redo:
    adjudicate an expired clock first
    pop the most recently removed decision
    rebuild game with its moves and install its paused reading
on a new legal move:
    discard unused decisions and their turn starts
    record the new turn start including the single increment
```

Replaying the line reconstructs repetition counts, castling rights and
en passant without charging time. Only the active line counts for draws.
The session ignores late search results, even for an identical position.
If a reply is still missing, a new search starts when play is allowed.

### Takeback — Example with five minutes and a two-second increment

After 1. e4 e5 the clocks show 4:50 and 4:55. White spends eight seconds
on 2. Nf3 and gets two back. Black spends three seconds on 2... Nc6 and
also gets two back. White thinks for another four seconds.

| Action | White | Black | Last move |
|---|---:|---:|---|
| Before undo | 4:40 | 4:54 | Nc6 |
| Undo | 4:50 | 4:55 | e5 |
| Undo again | 5:00 | 5:00 | None |
| Save, load and redo once | 4:50 | 4:55 | e5 |
| Redo again | 4:40 | 4:54 | Nc6 |

Undo once more, resume and play 2. Bc4 after five seconds. White has
4:47 and Black 4:55. The earlier knight moves are no longer available.
If White had taken back Nf3 while Black was still thinking after two
seconds, redo would have restored 4:44 and 4:53 with Black to move.

### Takeback — Persistence and cost

The saved checkpoint
contains a legal game line, result, clock settings and relative durations.

For n recorded plies, including redo, the timeline needs O(n) space.
Copying a prefix takes O(n) time. Restoring a line also incurs one game
replay, including the rule checks for each move. A format 1 timed save
provides only its current reading. That ply becomes the earliest boundary
even after a new save. Untimed games can reconstruct sides from the start.
Finished games and two-player games permit review and practice only.

NChess tests use a fake time source to check an illegal move, one increment
per legal move, a saved game's two balances and flag adjudication.
In NChess, `LocalGameSession` owns the decision rules and `TurnHistory`
validates the timeline. `TakebackTest.exactTimedRoundTripAndBranch` and
`TakebackTest.partialTurnDoesNotReviveTheOldWorker` exercise both examples.
