# NChess documentation

[Product specification](SPECIFICATION.md) · [Architecture decisions](SPECIFICATION.md#architecture-decisions) · [Verification](VERIFICATION.md)

**Handbooks** · [Player](USER_GUIDE.md) · [Operator](OPERATIONS.md) · [Developer](DEVELOPMENT.md)

[By capability](#by-capability) · [Project home](../README.md)

**Development · 1.0.1-SNAPSHOT** · Read each handbook directly in Markdown.

**Evidence baseline** · [Source at 7259761](https://github.com/kneitzel/NChess/tree/725976148c7b2646aae9b52fc538a1eb50baf4d6) · 19 December 2026

The handbook covers live play, analysis, learning, saved data and desktop support.
Start with the [task list](USER_GUIDE.md#player-guide) for a walkthrough or the
[rule index](#functional-specification) to trace an outcome into implementation and tests.
For an installed copy of version 1.0.0, use the [release guide](https://github.com/kneitzel/NChess/blob/v1.0.0/README.md).

For authors, see [how sections enter the player guide](handbooks/README.md).

[Application architecture](architecture.md) · [Teaching game](DEVELOPMENT.md#working-through-the-bundled-teaching-game) · [Opening data and endings](DEVELOPMENT.md#exploring-openings-and-endgame-lessons)

## By capability

### [Replaying a game](USER_GUIDE.md#inspect-a-position)

| Topic | Player task | Implementation | Operations |
| --- | --- | --- | --- |
| Notation | [Inspect a position](USER_GUIDE.md#inspect-a-position) | [Move selection](DEVELOPMENT.md#move-selection-and-jumps) | [Check the game state](OPERATIONS.md#troubleshooting-replay) |
| Automatic replay | [Play and pause](USER_GUIDE.md#play-and-pause) | [Cursor and timer](DEVELOPMENT.md#cursor-and-timer) | [Check playback](OPERATIONS.md#check-replay-and-about) |
| Move numbers | [Jump to a move](USER_GUIDE.md#jump-to-a-move) | [Target matching](DEVELOPMENT.md#move-selection-and-jumps) | [Resolve a failed jump](OPERATIONS.md#troubleshooting-replay) |
| Menus | [Resume after opening a menu](USER_GUIDE.md#resume-after-opening-a-menu) | [Interruptions](DEVELOPMENT.md#interruptions) | [Check replay and About](OPERATIONS.md#check-replay-and-about) |

Read [the replay rules](SPECIFICATION.md#replay), inspect
[the checks for each rule](VERIFICATION.md#replay-checks) or
review [the open menu decision](VERIFICATION.md#menu-interruption).

### [About NChess and platform menus](USER_GUIDE.md#open-and-close-the-window)

| Topic | Player task | Implementation | Operations |
| --- | --- | --- | --- |
| Menus and window | [Open and close About](USER_GUIDE.md#open-and-close-the-window) | [Window lifecycle](DEVELOPMENT.md#menu-and-window-lifecycle) | [Check an installation](OPERATIONS.md#check-an-installation) |
| Credits and licenses | [Read a license offline](USER_GUIDE.md#read-a-license-offline) | [Document lookup](DEVELOPMENT.md#catalogue-and-local-documents) | [Recover a missing text](OPERATIONS.md#recover-from-a-missing-text) |
| Support | [Share system information](USER_GUIDE.md#share-system-information) | [Report fields and clipboard](DEVELOPMENT.md#support-report) | [Troubleshoot the report](OPERATIONS.md#troubleshooting-about-nchess) |

Read [the six rules](SPECIFICATION.md#about), inspect
[the checks for each rule](VERIFICATION.md#about-checks) or
review [behavior awaiting a decision](VERIFICATION.md#observed-behavior-awaiting-a-decision).

### [Local game checkpoints](USER_GUIDE.md#save-a-game)

[Save](USER_GUIDE.md#save-a-game) · [Reopen](USER_GUIDE.md#reopen-a-game) · [File and clock handling](DEVELOPMENT.md#save-and-restore-boundaries) · [Recovery checks](OPERATIONS.md#rehearse-recovery)

### Choose the right format

| Goal | Use | Boundary |
| --- | --- | --- |
| Resume timed play | [Checkpoint](USER_GUIDE.md#save-a-game) | Reopen paused, including local decision history. |
| Continue editing variations | [Study document](USER_GUIDE.md#edit-a-study-and-recover-work) | Preserve the tree independently of the live game. |
| Exchange a game | [PGN](USER_GUIDE.md#exchange-games-and-variations) | Inspect tags and comments before sharing. |
| Show one position | [FEN](USER_GUIDE.md#set-up-a-position) | Prior repetitions and clock balances are outside the format. |
| Carry personal learning progress | [Private backup](USER_GUIDE.md#review-dates-and-privacy) | The copy is unencrypted and independent of game files. |
| Share an original exercise | [Lesson folder](USER_GUIDE.md#exchange-lessons-offline) | Keep all three files and check authorship and permissions. |

## Functional specification

[Read all requirements and architecture decisions](SPECIFICATION.md)

| Capability | Terms and scope | Expected outcomes | Examples |
| --- | --- | --- | --- |
| Replay | [Position, half-move and time](USER_GUIDE.md#replay-terms-and-boundaries) | [REPLAY-01 through REPLAY-06](SPECIFICATION.md#replay) | [Timed play and a Black start](USER_GUIDE.md#replay-worked-examples) |
| About and platform menus | [Clock, engines and credits](USER_GUIDE.md#about-terms-and-boundaries) | [ABOUT-01 through ABOUT-06](SPECIFICATION.md#about) | [Licenses and changed settings](USER_GUIDE.md#about-worked-examples) |
| Checkpoints | [Local state](USER_GUIDE.md#save-a-game) | [SAVE-01 through SAVE-03](SPECIFICATION.md#checkpoints) | [Time away](USER_GUIDE.md#checkpoints-worked-example) |

| Task | Rules | Design | Support | Evidence |
| --- | --- | --- | --- | --- |
| [Start and finish a game](USER_GUIDE.md#start-and-finish-a-game) | [GAME-01 – GAME-02](SPECIFICATION.md#game) | [Code](DEVELOPMENT.md#start-and-finish-a-game) | [Operations](OPERATIONS.md#start-and-finish-a-game) | [Tests](VERIFICATION.md#game-checks) |
| [Move, rotate and mark the board](USER_GUIDE.md#moving-a-piece) | [BOARD-01 – BOARD-03](SPECIFICATION.md#board) | [Code](DEVELOPMENT.md#move-rotate-and-mark-the-board) | [Operations](OPERATIONS.md#move-rotate-and-mark-the-board) | [Tests](VERIFICATION.md#board-checks) |
| [Read and pause a game clock](USER_GUIDE.md#read-and-pause-a-game-clock) | [TIME-01 – TIME-02](SPECIFICATION.md#clock) | [Code](DEVELOPMENT.md#read-and-pause-a-game-clock) | [Operations](OPERATIONS.md#read-and-pause-a-game-clock) | [Tests](VERIFICATION.md#clock-checks) |
| [Return to an earlier decision](USER_GUIDE.md#reviewing-and-practising-a-game) | [UNDO-01 – UNDO-02](SPECIFICATION.md#takeback) | [Code](DEVELOPMENT.md#return-to-an-earlier-decision) | [Operations](OPERATIONS.md#return-to-an-earlier-decision) | [Tests](VERIFICATION.md#takeback-checks) |
| [Set up a position](USER_GUIDE.md#set-up-a-position) | [FEN-01 – FEN-02](SPECIFICATION.md#position) | [Code](DEVELOPMENT.md#set-up-a-position) | [Operations](OPERATIONS.md#set-up-a-position) | [Tests](VERIFICATION.md#position-checks) |
| [Exchange games and variations](USER_GUIDE.md#exchange-games-and-variations) | [PGN-01 – PGN-02](SPECIFICATION.md#pgn) | [Code](DEVELOPMENT.md#exchange-games-and-variations) | [Operations](OPERATIONS.md#exchange-games-and-variations) | [Tests](VERIFICATION.md#pgn-checks) |
| [Edit a study and recover work](USER_GUIDE.md#edit-a-study-and-recover-work) | [STUDY-01 – STUDY-02](SPECIFICATION.md#study) | [Code](DEVELOPMENT.md#edit-a-study-and-recover-work) | [Operations](OPERATIONS.md#edit-a-study-and-recover-work) | [Tests](VERIFICATION.md#study-checks) |
| [Interpret and retain a finding](USER_GUIDE.md#interpret-and-retain-a-finding) | [EVAL-01 – EVAL-02](SPECIFICATION.md#analysis) | [Code](DEVELOPMENT.md#interpret-and-retain-a-finding) | [Operations](OPERATIONS.md#interpret-and-retain-a-finding) | [Tests](VERIFICATION.md#analysis-checks) |
| [Configure an engine and notation](USER_GUIDE.md#configure-an-engine-and-notation) | [PREF-01 – PREF-02](SPECIFICATION.md#settings) | [Code](DEVELOPMENT.md#configure-an-engine-and-notation) | [Operations](OPERATIONS.md#configure-an-engine-and-notation) | [Tests](VERIFICATION.md#settings-checks) |
| [Store games and import an optional download](USER_GUIDE.md#store-games-and-import-an-optional-download) | [ARCH-01 – ARCH-02](SPECIFICATION.md#archive) | [Code](DEVELOPMENT.md#store-games-and-import-an-optional-download) | [Operations](OPERATIONS.md#store-games-and-import-an-optional-download) | [Tests](VERIFICATION.md#archive-checks) |
| [Find a position across documents](USER_GUIDE.md#search-by-position) | [FIND-01 – FIND-02](SPECIFICATION.md#search) | [Code](DEVELOPMENT.md#find-a-position-across-documents) | [Operations](OPERATIONS.md#find-a-position-across-documents) | [Tests](VERIFICATION.md#search-checks) |
| [Explore opening names and observations](USER_GUIDE.md#exploring-openings-offline) | [BOOK-01 – BOOK-02](SPECIFICATION.md#openings) | [Code](DEVELOPMENT.md#explore-opening-names-and-observations) | [Operations](OPERATIONS.md#explore-opening-names-and-observations) | [Tests](VERIFICATION.md#openings-checks) |
| [Practise the Italian Game](USER_GUIDE.md#italian-game-lesson) | [ITAL-01 – ITAL-02](SPECIFICATION.md#italian) | [Code](DEVELOPMENT.md#practise-the-italian-game) | [Operations](OPERATIONS.md#practise-the-italian-game) | [Tests](VERIFICATION.md#italian-checks) |
| [Review tactical exercises](USER_GUIDE.md#tactical-practice) | [TACT-01 – TACT-02](SPECIFICATION.md#tactics) | [Code](DEVELOPMENT.md#review-tactical-exercises) | [Operations](OPERATIONS.md#review-tactical-exercises) | [Tests](VERIFICATION.md#tactics-checks) |
| [Check an endgame goal](USER_GUIDE.md#endgame-practice) | [END-01 – END-02](SPECIFICATION.md#endings) | [Code](DEVELOPMENT.md#check-an-endgame-goal) | [Operations](OPERATIONS.md#check-an-endgame-goal) | [Tests](VERIFICATION.md#endings-checks) |
| [Turn a completed game into personal questions](USER_GUIDE.md#review-your-own-completed-game) | [REVIEW-01 – REVIEW-02](SPECIFICATION.md#personal-review) | [Code](DEVELOPMENT.md#turn-a-completed-game-into-personal-questions) | [Operations](OPERATIONS.md#turn-a-completed-game-into-personal-questions) | [Tests](VERIFICATION.md#personal-review-checks) |
| [Schedule reviews and protect progress](USER_GUIDE.md#review-dates-and-privacy) | [PROFILE-01 – PROFILE-02](SPECIFICATION.md#profile) | [Code](DEVELOPMENT.md#schedule-reviews-and-protect-progress) | [Operations](OPERATIONS.md#schedule-reviews-and-protect-progress) | [Tests](VERIFICATION.md#profile-checks) |
| [Exchange an original lesson](USER_GUIDE.md#exchange-lessons-offline) | [LESSON-01 – LESSON-02](SPECIFICATION.md#lesson-packages) | [Code](DEVELOPMENT.md#exchange-an-original-lesson) | [Operations](OPERATIONS.md#exchange-an-original-lesson) | [Tests](VERIFICATION.md#lesson-packages-checks) |
| [Check the desktop installation](USER_GUIDE.md#check-the-desktop-installation) | [APP-01 – APP-02](SPECIFICATION.md#desktop) | [Code](DEVELOPMENT.md#check-the-desktop-installation) | [Operations](OPERATIONS.md#check-the-desktop-installation) | [Tests](VERIFICATION.md#desktop-checks) |

**Open decisions** · [Menu interruption during replay](VERIFICATION.md#menu-interruption) · [Clock and report freshness in About](VERIFICATION.md#observed-behavior-awaiting-a-decision)
