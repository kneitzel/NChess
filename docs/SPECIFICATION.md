# NChess product specification

**Development line 1.0.1-SNAPSHOT · Java 25 · JavaFX desktop**

NChess lets a player play standard chess against another local player or a computer, inspect positions, work on a study, practise and exchange games. The installed application works offline with its bundled runtime and examples. A player may configure local tools and choose an explicit external download. The application does not operate a hosted chess service.

## Contents

[Architecture decisions](#architecture-decisions) · [Functional specification](#functional-specification) · [Open decisions](#open-decisions)

- [Check the desktop installation](#desktop)
- [Configure an engine and notation](#settings)
- [Schedule reviews and protect progress](#profile)
- [Start and finish a game](#game)
- [Move, rotate and mark the board](#board)
- [Read and pause a game clock](#clock)
- [Return to an earlier decision](#takeback)
- [Local game checkpoints](#checkpoints)
- [Replaying a game](#replay)
- [Store games and import an optional download](#archive)
- [Exchange games and variations](#pgn)
- [Set up a position](#position)
- [Edit a study and recover work](#study)
- [Interpret and retain a finding](#analysis)
- [Find a position across documents](#search)
- [Turn a completed game into personal questions](#personal-review)
- [Explore opening names and observations](#openings)
- [Exchange an original lesson](#lesson-packages)
- [Practise the Italian Game](#italian)
- [Review tactical exercises](#tactics)
- [Check an endgame goal](#endings)
- [About NChess and platform menus](#about)

## Vocabulary and boundaries

- A **half-move** is one move by one side. A turn number can begin with Black or end after White. A **live game** has one played line, a result and optional clock balances.
- **Review** shows a recorded position. **Replay** moves the review cursor automatically. Its interval is independent of the live game clock. Returning to the live position shows the most recently played position.
- A **study** is an independent editable tree. Its cursor identifies a node, including when another node has the same board position. **Analysis** attaches evidence to the selected position and its history.
- A **checkpoint** resumes local play, a native document preserves a study, PGN exchanges annotated moves and FEN transfers one position. A personal backup carries local progress. A lesson package carries selected original teaching content.
- A **credit** describes a contribution. A **local document** contains an original license or notice. Multiple texts may belong to one credit and several credits may share a document. The **support report** is the shareable subset of the displayed information.

## Operating constraints

A player can start from the standard setup or a valid Forsyth–Edwards
Notation (FEN) position. Portable Game Notation (PGN) exchanges moves and
annotations. External engines use the Universal Chess Interface (UCI).
The player supplies any external credentials, files and licenses. No
automatic upload of games, reports or personal training data is part of
the product. The desktop targets macOS, Windows and Linux. A missing
external service must leave the bundled examples usable. Failures must
preserve the current game and distinguish an invalid input from a failed
write. German control labels identify commands in the current interface.

## Architecture decisions

| Boundary | Decision | Reason and consequence |
| --- | --- | --- |
| Distribution | Package an application image per host with its own Java runtime, platform JavaFX modules, notices and local examples. | The user can run without an installed JDK or network. A JVM test alone cannot establish launcher behavior on another OS. |
| Library integration | Consume the pinned NeitzelLib 1.0.12 chess and chessfx artifacts. Delegate move legality and search to chess and board rendering and gestures to chessfx. | The application retains the game, clocks and command policy. Rotating a board or drawing an arrow cannot commit a move. |
| State and threading | LocalGameSession owns the played line. GameViewModel publishes snapshots to JavaFX. Worker replies carry the request identity and are accepted only while current. | Restarting, navigating or changing search settings can invalidate a reply even when the new position looks identical. |
| Time and undo | Store clock readings at turn transitions and at undo. Restore a human decision boundary and pause before continuing. | An increment cannot reconstruct time already spent on a later move. Redo preserves both balances and a new line discards obsolete continuations. |
| Review | Keep the cursor and playback timer separate from the live session. | Browsing leaves the recorded line intact. The live clock and a pending computer move can continue during review. |
| Saving | Validate complete input before replacing current state. Preserve existing files on a failed replacement. | A rejected checkpoint cannot destroy the active game. The time spent away is excluded when a paused save is restored. |
| Study | Use stable node identities, separate annotations and reversible edits. Pause live play while editing an independent copy. | Alternative continuations and recovery do not rewrite the played game. Undo can restore the same annotated node. |
| Analysis | Associate a report with its document, node, history, settings and engine. Adopt an analysed line only on request. | A late result cannot overwrite another study. Preserve handwritten notes and compare compatible scores only. |
| Files and search | Keep data local under the configured directory, defaulting to `~/.nchess`. Rebuild derived indexes from original documents. | A damaged cache can be replaced. Removing a cache does not delete the original game. Recovery stays an explicit choice. |
| Optional integrations | Use player-selected files, engines, tablebases and explicit network actions. Keep a built-in fallback. | The user controls provider access, credentials and costs. Missing optional data does not prevent local play. |
| Lessons | Separate exercise identity from prose, local progress and the active study. Track first attempts and schedule by local calendar date. | Reordering a deck does not reset a decision. A learning revision can invalidate an obsolete answer. Export excludes private history. |
| Knowledge | Distinguish opening names from observed counts and endgame heuristics from exact results. | A sample describes its own data source. It cannot establish a population frequency or a proof of mate. |
| Support and rights | Maintain one bilingual catalogue and bundled texts. Copy only the shareable report to the local clipboard. | Players can inspect notices offline and decide whether to send a report. Private paths, settings and games stay outside the copied report. |

## Open decisions

There are no pending decisions. The following policies are part of the contract.

- A1 · Refresh a reused About window on request. The public report stays stable between refreshes so a player can review what will be copied.
- A2 · Menu browsing interrupts only automatic replay. Dismissal resumes an unchanged review. A command ends the interruption without restarting replay.
- D2 · Information windows leave the clock under player control. Opening a report cannot extend a player's time.

## Functional specification

**Choose the task that matches your intention**

- **Continue a game tomorrow.** [Start a game](#game), choose a [clock](#clock) and save a [checkpoint](#checkpoints). A [PGN](#pgn) is for exchanging moves and annotations.
- **Look back without losing a continuation.** [Replay](#replay) shows what happened. A [study](#study) lets you explore what might have happened. Use [takeback](#takeback) when you want to change the game itself.
- **Learn from a finished game.** Pick decisions for [personal review](#personal-review), examine the [analysis](#analysis) and revisit them through your [profile](#profile).
- **Prepare a lesson.** [Find a position](#search) or [set one up](#position), develop a line in a [study](#study) and select the material to [share](#lesson-packages).

**How to read the rules.** Each section explains a player's goal and its
limits. The table then pairs an action with an observable result. A rule
such as `ABOUT-01` has a stable ID within NChess. In the project's verification
document, the suffix identifies an individual outcome. For example,
`ABOUT-01/M` covers where the menu appears and `ABOUT-01/O` covers opening
the window. One can work even if the other still needs a check.

### Desktop

**Check the desktop installation**

A player who installs NChess should be able to start a local game on the target
computer using the supplied application bundle. Opening a shared game with the
computer offline lets the player check that the board, notation and menus are
available without setting up a separate engine or account.

The launcher, runtime and resources belong together. A successful launch on one
operating system tells a maintainer little about the native menus or packaging on
another. Each target needs its own installation check.

| ID | Starting state and action | Expected result |
| --- | --- | --- |
| APP-01 | Launch the macOS image in the offline relocation check | The native window presents the title and all 64 board squares. |
| APP-02 | Start the same candidate on other platforms | The packaged runtime and required resources work on the target operating system. |

### Settings

**Configure an engine and notation**

A player can choose how the board looks, how moves appear in the score and which
opponent to use. For example, a player can read localized piece initials on screen and
still exchange a game in international notation. Defaults for the next game are
separate from the moves already played.

An external engine is a local program selected by the player. Its location may change
between sessions. The player needs to see when that choice is unavailable and be able
to select a replacement. A pending reply from the previous engine has no place in the
new search.

| ID | Starting state and action | Expected result |
| --- | --- | --- |
| PREF-01 | Restart after the selected executable goes missing | The stored settings load and the missing-engine condition is visible to the model. |
| PREF-02 | Replace an engine during search | The old move is discarded and the replacement can play. |

### Profile

**Schedule reviews and protect progress**

A learner returning after several days needs to know which decisions to practise
again. The profile uses previous attempts and local dates to schedule reviews.
Repeating an easy task early and solving a due task independently have different
effects. A missed goal brings the decision back for earlier practice.

Before clearing the active profile, the learner can make a separate private backup.
The profile covers personal learning data. A separately saved game remains under the
player's control, and clearing the profile leaves independent backup copies to be
managed separately.

| ID | Starting state and action | Expected result |
| --- | --- | --- |
| PROFILE-01 | Repeat an early success, then miss a goal | Early repetition does not accelerate the schedule. A miss resets it to the following day. |
| PROFILE-02 | Back up and delete an active profile | Learning files have independent copies. An unrelated PGN survives and stays out of the backup. |

### Game

**Start and finish a game**

Two people can share one board, or a player can choose a side and face the computer.
They agree on the initial position and time conditions before play. The game records
legal moves in turn and shows whose decision is due. A player can claim a draw when
eligible, offer an agreed draw or resign.

A result such as checkmate ends play on that line. The score remains available for
review. Starting a new game creates a separate contest, even if its starting board is
identical to the last one.

| ID | Starting state and action | Expected result |
| --- | --- | --- |
| GAME-01 | Complete a shared game with checkmate | The result identifies the winner and subsequent human moves are refused. |
| GAME-02 | A search from an earlier turn completes after a restart | The stale reply cannot alter the new game. |

### Board

**Move, rotate and mark the board**

A player uses the board to make a move, see the position from the other side or
explain an idea. A click sequence, drag or keyboard selection can express the same
move. Promotion also needs a piece choice. Only a move accepted in the active game
changes the played line.

A coach can rotate the board and mark candidate squares without taking a turn.
Personal drawings and program hints can coexist, so clearing a demonstration leaves
the program's guidance available.

| ID | Starting state and action | Expected result |
| --- | --- | --- |
| BOARD-01 | Flip the initial board | Orientation changes while the position object stays the same. |
| BOARD-02 | Drag a legal move on the live board | The live game accepts it and shows the last move. |
| BOARD-03 | Clear the player drawings when an engine arrow is shown | Engine arrows survive removal of user drawings. |

### Clock

**Read and pause a game clock**

In a timed game each player spends their own remaining time while deciding. A legal
move passes the turn and applies any agreed increment. For example, starting with ten
seconds, spending three and earning two leaves nine. Trying an illegal move does not
pass the turn.

A player stepping away needs to pause the game clock explicitly. Pausing a replay
controls the display only. When time runs out the opponent's ability to give mate
matters to the result. About leaves timekeeping unchanged and warns the player while the clock runs.

| ID | Starting state and action | Expected result |
| --- | --- | --- |
| TIME-01 | Try an illegal move, then make a valid timed move | The illegal attempt consumes time. The valid move receives the increment. |
| TIME-02 | A player flags against a bare king | The game ends as a time-forfeit draw in this case. |
| TIME-03 | Open, refresh or close About during a timed game. | A running clock keeps counting down and About displays a warning while it runs. A paused clock stays paused. |

### Takeback

**Return to an earlier decision**

A player practising against the computer may want to replace the last decision after
seeing the reply. Taking back that turn returns to the point where the player chose a
move. Redo can restore the recorded reply and remaining times, so a player can compare
the original line before continuing.

A legal replacement commits the new direction and gives up the old redo path. For an
experiment that should leave the played line intact, the player can practise from the
position separately.

| ID | Starting state and action | Expected result |
| --- | --- | --- |
| UNDO-01 | Undo and redo a completed timed turn | The recorded line and both clock values return in a paused state. |
| UNDO-02 | After undo attempt an illegal move and then a legal alternative | Only the legal alternative clears redo. |

### Checkpoints

**Local game checkpoints**

A player interrupting a timed game needs to resume with the same position, side to
move and remaining time. Saving a checkpoint records the game locally. Opening it
later gives the player a chance to inspect the board before restarting the clock. Time
away from the computer costs neither side any time.

The checkpoint preserves the game independently of a running engine or replay cursor.
Opening a questionable file must leave the current game available until the saved
state has been checked. The player needs a clear failure indication if the save cannot
be completed.

| ID | Starting state and action | Expected result |
| --- | --- | --- |
| SAVE-01 | Save an ongoing timed game, wait and open the file. | The played position, active side and remaining times are restored. The clock stays paused until resumed. Time spent away is free. |
| SAVE-02 | Open an unsupported or inconsistent checkpoint during a game. | Invalid data is rejected before replacing the game. The desktop reports the failure. |
| SAVE-03 | Save to a destination that cannot be replaced. | The application reports failure. A failed replacement of a nonempty directory leaves its existing file intact. |

### Replay

**Replaying a game**

A spectator or player can follow how a position arose by stepping through the recorded
moves or letting the score advance automatically. For example, selecting Black's reply
shows the board after that reply. The viewer can pause there, compare the preceding
move and return to the current game.

Inspection is read-only. A clock can keep running and the computer may add a reply
while the viewer is looking back. Returning to the game follows its latest state. Opening a menu suspends replay until the player dismisses it or chooses a command.

| ID | Starting state and action | Expected result |
| --- | --- | --- |
| REPLAY-01 | Select a move or step through the score. | Each occupied **Weiß** or **Schwarz** cell identifies the position after that half-move. **Anfang** selects the game's starting position. The arrows move one half-move at a time. |
| REPLAY-02 | Inspect an earlier position in a running game. | The board is read-only. Browsing does not take back a move, alter the recorded line or suspend the clock or computer. A reply can extend the line during review. |
| REPLAY-03 | Start or resume playback. | With no moves, playback is unavailable. From the current position it starts at the beginning. From review it continues from the displayed position. Each interval advances one half-move. Changing speed restarts the delay at the same position. |
| REPLAY-04 | Pause or navigate manually. | **Pause** cancels automatic advancement at the displayed position. Manual navigation cancels it before selecting a position. The game clock has its own control. Adding a drawing or leaving **Notation** also stops playback. Showing Datei or Hilfe suspends automatic replay. Dismissing the last menu resumes only a previously running replay after a fresh interval if the game and cursor are unchanged. A command including About, manual stop, move, result or replacement cancels resumption. |
| REPLAY-05 | Jump to a move. | Match the turn number and optional side in the played line. A bare number selects the first available side. An invalid or absent target leaves the position unchanged and playback stopped. |
| REPLAY-06 | Reach the last recorded half-move or choose **Zur Partie**. | Automatic playback stops. The board follows the current game again. A finished game stays finished and a paused clock stays paused. |

### Archive

**Store games and import an optional download**

A player building a local collection can store a game with identifying details and
retrieve it later for study. Local files provide an offline route. For their own
completed standard games a player may also choose a date range and explicitly request
a download from Lichess.

A remote request depends on the service and its limits. An interrupted page cannot be
treated as a complete group of games. The player can stop importing and continue
working with material already held locally.

| ID | Starting state and action | Expected result |
| --- | --- | --- |
| ARCH-01 | A downloaded page is truncated | The incomplete page adds no archive entry. An explicit fresh request can succeed. |
| ARCH-02 | The service requests a longer delay | The importer respects the requested deadline before retry. |

### Pgn

**Exchange games and variations**

A player exchanging a game with a coach can import PGN from a file or the clipboard,
inspect the import report and choose the intended game. When exporting, the active
context matters. The game contributes its played line, while a study can include
alternatives and comments.

A player who needs to resume a timed session with its undo history should use a
checkpoint. If a slow import finishes after the player has edited the document, those
newer edits must remain available.

| ID | Starting state and action | Expected result |
| --- | --- | --- |
| PGN-01 | Export an edited variation and read it again | The nested move and its comment survive the round trip. |
| PGN-02 | An edit finishes while a PGN import is pending | The later import result cannot overwrite the edit. |

### Position

**Set up a position**

A coach can recreate a position from a diagram or transfer a study position as FEN.
The side to move, castling rights and other position fields matter even when the
pieces look identical. The player can check a draft before using it as a new starting
point.

A rejected draft leaves the open position available for further work. A valid FEN
describes one position. To reconstruct earlier occurrences for a repetition claim the
player also needs the preceding game history.

| ID | Starting state and action | Expected result |
| --- | --- | --- |
| FEN-01 | Validate an invalid edited board | The invalid draft is rejected without replacing the open position. |
| FEN-02 | Copy FEN from a study that differs from live play | The clipboard describes the selected study position. |

### Study

**Edit a study and recover work**

A player can pause live play and copy the game into a study to try a different reply.
The original score stays intact. The player can keep several continuations, attach
comments to particular moves and undo an edit without losing the identity of the
restored branch. Two paths reaching the same board may tell different stories.

Saving a study keeps the edited tree for later work. After an interruption the player
can inspect the recovery document and decide which version to keep before saving
again.

| ID | Starting state and action | Expected result |
| --- | --- | --- |
| STUDY-01 | Undo and redo an annotated branch | The restored node retains its identity and annotations. |
| STUDY-02 | Change an analysis copy | The original game keeps its moves and position. |

### Analysis

**Interpret and retain a finding**

A player investigating a difficult decision can request an evaluation of one study
position or examine the game line. The candidate move, score and continuation help
explain a possible improvement. The player decides whether to keep the finding or
adopt a suggested line. Personal commentary stays separate.

A finding belongs to the position and history that were examined under the chosen
settings. If the player selects another branch while the calculation runs, a late
answer cannot be presented as advice for the new selection.

| ID | Starting state and action | Expected result |
| --- | --- | --- |
| EVAL-01 | Move to another node before a queued finding arrives | The late result is discarded. |
| EVAL-02 | Analyze the main line and save evidence | Existing comments remain unchanged. |

### Search

**Find a position across documents**

A player who recognizes a familiar structure can look for examples in a chosen
collection. An exact search answers where the position occurred. A broader search can
find games with related material or a similar preceding move. The player opens a hit
in context to judge whether the comparison is useful.

An index can speed up repeated searches. Its entries may become outdated when source
documents change. A stale hit requires a fresh search. Opening a reference creates an
independent copy so that experimenting preserves the source.

| ID | Starting state and action | Expected result |
| --- | --- | --- |
| FIND-01 | A reference result opens successfully | The copy has a fresh identity independent of the source. |
| FIND-02 | A result changes between search and opening | The dialog requests a fresh search on failed validation. |

### Personal-review

**Turn a completed game into personal questions**

After a completed game a player can select their side, mark up to three decisions and
propose alternatives before seeing the comparison. A proposed improvement might allow
a forced mate. Recording that finding separately lets the player revisit the question
without rewriting the study's original notes.

These questions are private practice material. The player can return to them later. If
an existing task file uses an unknown version, preserving its contents takes priority
over appending a new question.

| ID | Starting state and action | Expected result |
| --- | --- | --- |
| REVIEW-01 | Analyze a marked alternative with a mating refutation | The finding records the mate without editing the study annotation. |
| REVIEW-02 | Append to an unsupported version of the personal task file | The operation fails without overwriting the unknown format. |

### Openings

**Explore opening names and observations**

A learner can identify a familiar opening and inspect the continuations observed in a
selected sample. If a game leaves the recognized line, returning to the earlier
position helps explain where the name came from. The choices offered for the current
board must belong to that board.

The sample describes the games it contains. The frequency of a move alone cannot tell
the learner which move is best. If a replacement book is unreadable, the existing
choice remains available.

| ID | Starting state and action | Expected result |
| --- | --- | --- |
| BOOK-01 | Move beyond a recognized opening | An earlier name is identified as such and its moves are not offered for the new position. |
| BOOK-02 | An invalid book replaces the selected file on disk | The failed update leaves the saved settings and current in-memory selection intact. |

### Lesson-packages

**Exchange an original lesson**

A teacher can turn a selected study line into exercises with an identified author,
source and learning goal. The teacher previews the tasks and worksheet before sharing
an authorized copy. A learner can open the package and work through the intended
decisions without receiving the teacher's private commentary or personal progress.

The package files describe one lesson and must stay together. Changing the game file
or adding unrelated progress data makes the package unsuitable for import. The author
remains responsible for permission to share the selected material.

| ID | Starting state and action | Expected result |
| --- | --- | --- |
| LESSON-01 | Round-trip an original lesson with private source comments | The export contains the expected tasks without the private text and escapes worksheet markup. |
| LESSON-02 | An extra progress file or changed PGN appears in the package | Validation rejects the altered directory. |

### Italian

**Practise the Italian Game**

A learner studying the Italian Game can choose a side, try a move at a decision point
and compare alternative continuations. Hints provide progressively more assistance.
Free play lets the learner explore a different idea and return to the exercise.

The lesson covers a defined set of branches. Returning to an unfinished question
preserves the learner's first attempt and hints already used, so restarting the
application does not turn an assisted answer into a first attempt.

| ID | Starting state and action | Expected result |
| --- | --- | --- |
| ITAL-01 | Load the bundled lesson and traverse every annotated branch | The branches are legal and reach the expected nine endpoints. |
| ITAL-02 | Resume a partially answered question | The selected question, first attempt and hint count survive reopening. |

### Tactics

**Review tactical exercises**

A learner can choose a tactical theme or return to cards that previously caused
difficulty. The learner tries a move, considers the reply and compares the result with
the exercise goal. If several moves deliver the required immediate mate, each can
satisfy that goal.

A learner can take a card out of circulation temporarily. Suspending it preserves the
earlier review state so that restoring the card resumes the same learning task.

| ID | Starting state and action | Expected result |
| --- | --- | --- |
| TACT-01 | A card needs review and is suspended | It stays excluded after restart. Restoring it preserves the prior review state. |
| TACT-02 | A one-move mate has two valid answers | Both mating choices are accepted for that card. |

### Endings

**Check an endgame goal**

A learner practising an endgame chooses a position, checks which side is to move and
works toward the stated goal. A pawn race and a final mating move call for different
decisions. Free play lets the learner compare alternatives beyond the exercise
continuation.

The same arrangement of pieces can have different implications for a draw depending on
how many half-moves have passed since a pawn move or capture. The learner needs that
count alongside the positional goal. An exercise hint alone cannot prove the result of
every continuation.

| ID | Starting state and action | Expected result |
| --- | --- | --- |
| END-01 | Load the endgame set | Twelve exercises include both colors and checked mating continuations. |
| END-02 | Compare identical boards with different half-move counts | The display distinguishes 99, 100 and 150 half-moves. |

### About

**About NChess and platform menus**

A player checking an installation can open About through Help, identify the installed
version and inspect bundled acknowledgements and licenses offline. Someone reporting a
problem can review the technical details, copy a limited report and decide whether to
share it. The program sends nothing on the player's behalf.

The operating system determines where the player looks for the menu. A working command
alone does not establish that the menu is in the right place. Invoking About again refreshes the report without changing the state of the game clock.

| ID | Starting state and action | Expected result |
| --- | --- | --- |
| ABOUT-01 | With the main window active, find Help. | **Datei** and **Hilfe** appear in the system menu on macOS and inside the window on Windows and Linux. **Hilfe → Über NChess** opens About. |
| ABOUT-02 | Identify the installation. | The window shows the application version, author, website, course and source links. It also offers acknowledgements, licenses and system information. |
| ABOUT-03 | With no connection, open About and follow a local license. | Opening and local navigation require no network request. Activating an external project link asks the system browser to open it. |
| ABOUT-04 | Find a credit and inspect its license. | German descriptions identify contributions. A local license link selects the first associated original. The reader can select other texts, including available Java module notices, in a read-only viewer. |
| ABOUT-05 | Inspect, refresh and copy system information. | Invoking About again refreshes its existing window. **Aktualisieren** refreshes it in place. Copy uses exactly the displayed public text. With an external engine selected the clipboard receives the technical summary and a generic indication of external selection. The separate local label, engine path, options, game and player data stay out of the report. Nothing is submitted to support. |
| ABOUT-06 | A maintainer adds or updates a component. | German credits and English tables use the same entries. Checks flag missing or stale acknowledgements. |
