# NChess documentation

[By capability](#by-capability) · [By handbook](#by-handbook) · [Project home](../README.md)

**Development · 1.0.1-SNAPSHOT** · [Source at 7259761](https://github.com/kneitzel/NChess/tree/725976148c7b2646aae9b52fc538a1eb50baf4d6) · 19 December 2026

The handbook covers live play, analysis, learning, saved data and desktop support.
Start with the [task list](#player-guide) for a walkthrough or the
[rule index](#functional-specification) to trace an outcome into implementation and tests.
The development build includes local changes to the replay checks.
For an installed copy of version 1.0.0, use the [release guide](https://github.com/kneitzel/NChess/blob/v1.0.0/README.md).

For authors, see [how sections enter the player guide](handbooks/README.md).

## By capability

### [Replaying a game](replay/README.md)

| Topic | Player task | Implementation | Operations |
| --- | --- | --- | --- |
| Notation | [Inspect a position](replay/guide.md#inspect-a-position) | [Move selection](replay/implementation.md#move-selection-and-jumps) | [Check the game state](replay/operations.md#troubleshooting) |
| Automatic replay | [Play and pause](replay/guide.md#play-and-pause) | [Cursor and timer](replay/implementation.md#cursor-and-timer) | [Check playback](replay/operations.md#check-replay-and-about) |
| Move numbers | [Jump to a move](replay/guide.md#jump-to-a-move) | [Target matching](replay/implementation.md#move-selection-and-jumps) | [Resolve a failed jump](replay/operations.md#troubleshooting) |
| Menus | [Resume after opening a menu](replay/guide.md#resume-after-opening-a-menu) | [Interruptions](replay/implementation.md#interruptions) | [Check replay and About](replay/operations.md#check-replay-and-about) |

Read [the replay rules](replay/README.md#functional-specification), inspect
[the checks for each rule](replay/operations.md#verification-by-rule) or
review [the open menu decision](replay/README.md#menu-interruption).

### [About NChess and platform menus](about/README.md)

| Topic | Player task | Implementation | Operations |
| --- | --- | --- | --- |
| Menus and window | [Open and close About](about/guide.md#open-and-close-the-window) | [Window lifecycle](about/implementation.md#menu-and-window-lifecycle) | [Check an installation](about/operations.md#check-an-installation) |
| Credits and licenses | [Read a license offline](about/guide.md#read-a-license-offline) | [Document lookup](about/implementation.md#catalogue-and-local-documents) | [Recover a missing text](about/operations.md#recover-from-a-missing-text) |
| Support | [Share system information](about/guide.md#share-system-information) | [Report fields and clipboard](about/implementation.md#support-report) | [Troubleshoot the report](about/operations.md#troubleshooting) |

Read [the six rules](about/README.md#functional-specification), inspect
[the checks for each rule](about/operations.md#verification-by-rule) or
review [behavior awaiting a decision](about/README.md#observed-behavior-awaiting-a-decision).

### [Local game checkpoints](checkpoints/README.md)

[Save](checkpoints/guide.md#save-a-game) · [Reopen](checkpoints/guide.md#reopen-a-game) · [File and clock handling](checkpoints/implementation.md) · [Recovery checks](checkpoints/operations.md)

### Choose the right format

| Goal | Use | Boundary |
| --- | --- | --- |
| Resume timed play | [Checkpoint](checkpoints/README.md) | Reopen paused, including local decision history. |
| Continue editing variations | [Study document](topics/study.md) | Preserve the tree independently of the live game. |
| Exchange a game | [PGN](topics/pgn.md) | Inspect tags and comments before sharing. |
| Show one position | [FEN](topics/position.md) | Prior repetitions and clock balances are outside the format. |
| Carry personal learning progress | [Private backup](topics/profile.md) | The copy is unencrypted and independent of game files. |
| Share an original exercise | [Lesson folder](topics/lesson-packages.md) | Keep all three files and check authorship and permissions. |

## By handbook

[Player guide](#player-guide) · [Functional specification](#functional-specification) · [Operations manual](#operations-manual) · [Developer reference](#developer-reference) · [Verification](#verification)

### Player guide

1. **Start playing** · [New game and result](topics/game.md#task) · [Move a piece](../README.md#moving-a-piece) · [Draw on the board](../README.md#drawing-on-the-board) · [Manage the clock](topics/clock.md#task) · [Engine and notation](topics/settings.md#task)
2. **Look back** · [Inspect a position](replay/guide.md#inspect-a-position) · [Play and pause](replay/guide.md#play-and-pause) · [Jump to a move](replay/guide.md#jump-to-a-move) · [Resume after opening a menu](replay/guide.md#resume-after-opening-a-menu) · [Review and practise](../README.md#reviewing-and-practising-a-game)
3. **Save and exchange** · [Save a game](checkpoints/guide.md#save-a-game) · [Reopen a game](checkpoints/guide.md#reopen-a-game) · [Set up a position](topics/position.md#task) · [Exchange PGN](topics/pgn.md#task)
4. **Analyse** · [Edit a study](topics/study.md#task) · [Interpret a finding](topics/analysis.md#task) · [Manage the archive](topics/archive.md#task) · [Optional download](../README.md#optional-lichess-download) · [Search by position](../README.md#search-by-position)
5. **Learn** · [Explore openings offline](../README.md#exploring-openings-offline) · [Italian Game lesson](../README.md#italian-game-lesson) · [Tactical practice](../README.md#tactical-practice) · [Endgame practice](../README.md#endgame-practice)
6. **Review and teach** · [Review your own game](../README.md#review-your-own-completed-game) · [Review dates and privacy](../README.md#review-dates-and-privacy) · [Exchange lessons offline](../README.md#exchange-lessons-offline)
7. **Get help** · [Check the installation](topics/desktop.md#task) · [Open and close About](about/guide.md#open-and-close-the-window) · [Read a license offline](about/guide.md#read-a-license-offline) · [Share system information](about/guide.md#share-system-information)

### Functional specification

| Capability | Terms and scope | Expected outcomes | Examples |
| --- | --- | --- | --- |
| Replay | [Position, half-move and time](replay/README.md#terms-and-boundaries) | [REPLAY-01 through REPLAY-06](replay/README.md#functional-specification) | [Timed play and a Black start](replay/README.md#worked-examples) |
| About and platform menus | [Clock, engines and credits](about/README.md#terms-and-boundaries) | [ABOUT-01 through ABOUT-06](about/README.md#functional-specification) | [Licenses and changed settings](about/README.md#worked-examples) |
| Checkpoints | [Local state](checkpoints/README.md) | [SAVE-01 through SAVE-03](checkpoints/README.md#functional-specification) | [Time away](checkpoints/README.md#worked-example) |

| Task | Rules | Design | Support | Evidence |
| --- | --- | --- | --- | --- |
| [Start and finish a game](topics/game.md#task) | [GAME-01 – GAME-02](topics/game.md#functional-specification) | [Code](topics/game.md#implementation) | [Operations](topics/game.md#operations) | [Tests](topics/game.md#verification-by-rule) |
| [Move, rotate and mark the board](topics/board.md#task) | [BOARD-01 – BOARD-03](topics/board.md#functional-specification) | [Code](topics/board.md#implementation) | [Operations](topics/board.md#operations) | [Tests](topics/board.md#verification-by-rule) |
| [Read and pause a game clock](topics/clock.md#task) | [TIME-01 – TIME-02](topics/clock.md#functional-specification) | [Code](topics/clock.md#implementation) | [Operations](topics/clock.md#operations) | [Tests](topics/clock.md#verification-by-rule) |
| [Return to an earlier decision](topics/takeback.md#task) | [UNDO-01 – UNDO-02](topics/takeback.md#functional-specification) | [Code](topics/takeback.md#implementation) | [Operations](topics/takeback.md#operations) | [Tests](topics/takeback.md#verification-by-rule) |
| [Set up a position](topics/position.md#task) | [FEN-01 – FEN-02](topics/position.md#functional-specification) | [Code](topics/position.md#implementation) | [Operations](topics/position.md#operations) | [Tests](topics/position.md#verification-by-rule) |
| [Exchange games and variations](topics/pgn.md#task) | [PGN-01 – PGN-02](topics/pgn.md#functional-specification) | [Code](topics/pgn.md#implementation) | [Operations](topics/pgn.md#operations) | [Tests](topics/pgn.md#verification-by-rule) |
| [Edit a study and recover work](topics/study.md#task) | [STUDY-01 – STUDY-02](topics/study.md#functional-specification) | [Code](topics/study.md#implementation) | [Operations](topics/study.md#operations) | [Tests](topics/study.md#verification-by-rule) |
| [Interpret and retain a finding](topics/analysis.md#task) | [EVAL-01 – EVAL-02](topics/analysis.md#functional-specification) | [Code](topics/analysis.md#implementation) | [Operations](topics/analysis.md#operations) | [Tests](topics/analysis.md#verification-by-rule) |
| [Configure an engine and notation](topics/settings.md#task) | [PREF-01 – PREF-02](topics/settings.md#functional-specification) | [Code](topics/settings.md#implementation) | [Operations](topics/settings.md#operations) | [Tests](topics/settings.md#verification-by-rule) |
| [Store games and import an optional download](topics/archive.md#task) | [ARCH-01 – ARCH-02](topics/archive.md#functional-specification) | [Code](topics/archive.md#implementation) | [Operations](topics/archive.md#operations) | [Tests](topics/archive.md#verification-by-rule) |
| [Find a position across documents](topics/search.md#task) | [FIND-01 – FIND-02](topics/search.md#functional-specification) | [Code](topics/search.md#implementation) | [Operations](topics/search.md#operations) | [Tests](topics/search.md#verification-by-rule) |
| [Explore opening names and observations](topics/openings.md#task) | [BOOK-01 – BOOK-02](topics/openings.md#functional-specification) | [Code](topics/openings.md#implementation) | [Operations](topics/openings.md#operations) | [Tests](topics/openings.md#verification-by-rule) |
| [Practise the Italian Game](topics/italian.md#task) | [ITAL-01 – ITAL-02](topics/italian.md#functional-specification) | [Code](topics/italian.md#implementation) | [Operations](topics/italian.md#operations) | [Tests](topics/italian.md#verification-by-rule) |
| [Review tactical exercises](topics/tactics.md#task) | [TACT-01 – TACT-02](topics/tactics.md#functional-specification) | [Code](topics/tactics.md#implementation) | [Operations](topics/tactics.md#operations) | [Tests](topics/tactics.md#verification-by-rule) |
| [Check an endgame goal](topics/endings.md#task) | [END-01 – END-02](topics/endings.md#functional-specification) | [Code](topics/endings.md#implementation) | [Operations](topics/endings.md#operations) | [Tests](topics/endings.md#verification-by-rule) |
| [Turn a completed game into personal questions](topics/personal-review.md#task) | [REVIEW-01 – REVIEW-02](topics/personal-review.md#functional-specification) | [Code](topics/personal-review.md#implementation) | [Operations](topics/personal-review.md#operations) | [Tests](topics/personal-review.md#verification-by-rule) |
| [Schedule reviews and protect progress](topics/profile.md#task) | [PROFILE-01 – PROFILE-02](topics/profile.md#functional-specification) | [Code](topics/profile.md#implementation) | [Operations](topics/profile.md#operations) | [Tests](topics/profile.md#verification-by-rule) |
| [Exchange an original lesson](topics/lesson-packages.md#task) | [LESSON-01 – LESSON-02](topics/lesson-packages.md#functional-specification) | [Code](topics/lesson-packages.md#implementation) | [Operations](topics/lesson-packages.md#operations) | [Tests](topics/lesson-packages.md#verification-by-rule) |
| [Check the desktop installation](topics/desktop.md#task) | [APP-01 – APP-02](topics/desktop.md#functional-specification) | [Code](topics/desktop.md#implementation) | [Operations](topics/desktop.md#operations) | [Tests](topics/desktop.md#verification-by-rule) |

**Open decisions** · [Menu interruption during replay](replay/README.md#menu-interruption) · [Clock and report freshness in About](about/README.md#observed-behavior-awaiting-a-decision)

### Operations manual

The [rule index](#functional-specification) links to the recovery procedure for each task.
For data issues identify the active directory (default `~/.nchess`, override `nchess.dataDir`)
and [file type](#choose-the-right-format) first. Preserve originals before testing a
restored copy. For a clock complaint compare [timed play](topics/clock.md#operations),
[takeback](topics/takeback.md#operations) and [checkpoint recovery](checkpoints/operations.md).

1. [Check an installation using About](about/operations.md#check-an-installation)
2. [Check replay and About together](replay/operations.md#check-replay-and-about)
3. [Troubleshoot positions, jumps and clocks](replay/operations.md#troubleshooting)
4. [Troubleshoot menus, documents and copying](about/operations.md#troubleshooting) · [Diagnose the installed package](about/operations.md#diagnose-the-installed-package)
5. [Recover from a missing text](about/operations.md#recover-from-a-missing-text)
6. [Locate the sources accompanying desktop packages](../README.md#sources-accompanying-desktop-packages)

### Developer reference

~~~mermaid
flowchart LR
  View[MainView] --> Live[GameViewModel]
  Live --> Session[LocalGameSession]
  Session --> History[TurnHistory]
  View --> Notation[NotationPane]
  Notation --> Replay[GamePlayback]
  Replay --> Live
  View --> Pane[StudyPane]
  Pane --> Tree[StudyViewModel]
  Pane --> Files[ArchiveActions]
  Eval[AnalysisViewModel] --> Tree
  Train[TrainerPane] --> Cards[TrainingSession]
~~~

Follow the [implementation links](#functional-specification) to trace one path.
NChess uses the chess and chessfx artifacts selected by its [build](../pom.xml).

1. [Build and launch NChess](../README.md#build-and-launch)
2. **Replay** · [Components and data flow](replay/implementation.md#components-and-data-flow) · [Cursor and timer](replay/implementation.md#cursor-and-timer) · [Move selection and jumps](replay/implementation.md#move-selection-and-jumps)
3. **Menu interaction** · [Interruptions](replay/implementation.md#interruptions) · [Menu and window lifecycle](about/implementation.md#menu-and-window-lifecycle)
4. **About** · [Runtime and build boundaries](about/implementation.md#runtime-and-build-boundaries) · [Catalogue and local documents](about/implementation.md#catalogue-and-local-documents) · [Support report](about/implementation.md#support-report)
5. [Maintain the catalogue](about/operations.md#maintain-the-catalogue) · [Review credit requirements](../RIGHTS.md#maintaining-credits)

### Verification

The [rule index](#functional-specification) provides one check table per area.
Each table distinguishes model assertions, desktop checks and proposed tests.
For [saved games](checkpoints/operations.md#verification-by-rule), file rejection and
displaying an error are separate observations. Keep the dialog cases open.

1. **Replay** · [Rules, code and tests](replay/operations.md#verification-by-rule) · [Timing and platform limits](replay/operations.md#limits-of-the-checks)
2. **About** · [Rules, code and tests](about/operations.md#verification-by-rule) · [Coverage and catalogue gaps](about/operations.md#limits-of-the-checks)
3. **Both capabilities** · [Menu dismissal, About and the live clock](replay/operations.md#check-replay-and-about) · [Open decision A2](replay/README.md#menu-interruption)
