# NChess player handbook

[All handbooks](README.md) · [Specification](SPECIFICATION.md) · [Verification](VERIFICATION.md)

Choose a task below. The menu names match the German desktop application. Use [Operations](OPERATIONS.md) for recovery and installation checks.

## Player guide

1. **Start playing** · [New game and result](#start-and-finish-a-game) · [Move a piece](#moving-a-piece) · [Draw on the board](#drawing-on-the-board) · [Manage the clock](#read-and-pause-a-game-clock) · [Engine and notation](#configure-an-engine-and-notation)
2. **Look back** · [Inspect a position](#inspect-a-position) · [Play and pause](#play-and-pause) · [Jump to a move](#jump-to-a-move) · [Resume after opening a menu](#resume-after-opening-a-menu) · [Review and practise](#reviewing-and-practising-a-game)
3. **Save and exchange** · [Save a game](#save-a-game) · [Reopen a game](#reopen-a-game) · [Set up a position](#set-up-a-position) · [Exchange PGN](#exchange-games-and-variations)
4. **Analyse** · [Edit a study](#edit-a-study-and-recover-work) · [Interpret a finding](#interpret-and-retain-a-finding) · [Manage the archive](#store-games-and-import-an-optional-download) · [Optional download](#optional-lichess-download) · [Search by position](#search-by-position)
5. **Learn** · [Explore openings offline](#exploring-openings-offline) · [Italian Game lesson](#italian-game-lesson) · [Tactical practice](#tactical-practice) · [Endgame practice](#endgame-practice)
6. **Review and teach** · [Review your own game](#review-your-own-completed-game) · [Review dates and privacy](#review-dates-and-privacy) · [Exchange lessons offline](#exchange-lessons-offline)
7. **Get help** · [Check the installation](#check-the-desktop-installation) · [Open and close About](#open-and-close-the-window) · [Read a license offline](#read-a-license-offline) · [Share system information](#share-system-information)

## Start and finish a game
<!-- doc: id=game.use kind=task audience=player -->
<!-- relates: GAME-01 GAME-02 -->

Choose **Neue Partie**. Leave **Start-FEN** empty for the standard setup. Clear **Gegen Computer spielen** to share the board. Against the computer choose your color and strength. Check **Bedenkzeit** before **Partie starten**. Save the previous game first if you need it again.

Use the status line to follow whose turn it is. **Remis reklamieren** checks a claim. **Remis vereinbaren** requests agreement. To resign, return to live play and confirm **Aufgeben**.

## Moving a piece
<!-- doc: id=board.move kind=task audience=player -->
<!-- relates: BOARD-01 BOARD-02 -->

In a game or an editable study, drag a piece to a marked square or click
the source and destination in turn. Press Escape to cancel a drag. Dropping
outside the board or on an illegal square leaves the position unchanged.
With keyboard focus on the board, use the arrow keys to navigate, then
Enter or Space to select the piece and again to choose a destination.
For promotion, choose a piece in the dialog or press Q, R, B or N.

To look back without taking a move back, [inspect a position in Notation](#inspect-a-position).

Use **Brett drehen** to change your viewpoint. A drawing is temporary. Keep permanent observations in a study comment.

## Drawing on the board
<!-- doc: id=board.draw kind=task audience=player -->
<!-- relates: REPLAY-04 BOARD-03 -->

Right-click a square to toggle a ring. Drag with the right mouse button
to toggle a dashed arrow. With keyboard focus on the board, navigate with
the arrow keys and press **M** for a ring or **A** at each end of an arrow.
Escape cancels an unfinished gesture. Delete, Backspace or **Markierungen
löschen** clears your drawings and preserves solid engine arrows. Drawings
rotate with the board and disappear when the position or tab changes.
They stay out of PGN, studies and saved games.

Under **Einstellungen** choose **Hoher Kontrast**, reduce motion while
dragging or select German piece initials under **Figurenkürzel**. With
reduced motion the piece remains at its source until you drop it. The
move list can show `Sf3` while the exported PGN still contains `Nf3`.

## Read and pause a game clock
<!-- doc: id=clock.use kind=task audience=player -->
<!-- relates: TIME-01 TIME-02 TIME-03 -->

Select a timed game. Use **Uhr pausieren** before stepping away and **Fortsetzen** when ready. Watching a replay can consume live time. About shows a warning while the clock runs. Opening, refreshing or closing About leaves a paused clock paused. Opening the analysis tab pauses live play. Returning to the game leaves it paused.

With a two-second increment, a player who starts with ten seconds and spends three seconds on a legal move has nine left. An illegal attempt earns no increment.

## Configure an engine and notation
<!-- doc: id=settings.use kind=task audience=player -->
<!-- relates: PREF-01 PREF-02 -->

Open **Einstellungen**. Choose the board theme, motion preference and **Figurenkürzel**. Set defaults for the next game. For an external engine select a local executable you trust and are entitled to run. Use **Integrierte Engine nutzen** to return to the built-in opponent.

If a file moved, choose the new location and save. Start a test game and inspect the reported engine. The piece initial in notation can change while PGN remains international.

## Inspect a position
<!-- doc: id=replay.inspect kind=task audience=player -->
<!-- relates: REPLAY-01 REPLAY-02 REPLAY-04 REPLAY-06 -->

**Check the game clock first.** Looking back leaves a running clock active
and the computer can still reply. To stop time in a timed game, choose
**Uhr pausieren**. Use **Fortsetzen** when ready to continue play.

1. Open **Notation** in a local game with at least one move. The **Nr.**
   column gives the turn number. **Weiß** and **Schwarz** show the moves.
2. Select a move to see the position after it. **Rückblick** identifies
   an earlier position. Choose **Anfang** to see the starting board.
3. Use the **←** and **→** buttons to move one half-move at a time.
   The board cannot accept a new move while showing an earlier position.
4. Choose **Zur Partie** or select the last move. Look for **Aktuelle
   Stellung**. You can play again if the game and turn allow it.

To try a different move from an earlier position, use
[Hier üben](#reviewing-and-practising-a-game).

## Play and pause
<!-- doc: id=replay.play kind=task audience=player -->
<!-- relates: REPLAY-03 REPLAY-04 REPLAY-06 -->

1. In **Notation**, choose a delay per half-move. The choices are **0,5 s**,
   **1 s** (default), **2 s** and **4 s**.
2. Choose **Abspielen**. From **Aktuelle Stellung** this shows the starting
   position first. To start partway through, select an earlier move first.
3. Choose **Pause** to hold the displayed position. Change the speed if
   needed. Choose **Abspielen** again to continue.
4. At the end, **Aktuelle Stellung** returns automatically. To watch the
   game again, choose **Abspielen**.

To replay only the last few moves, [jump to a move](#jump-to-a-move) before starting.

**Pause** controls the replay only. If a menu interrupts playback, follow
[Resume after opening a menu](#resume-after-opening-a-menu).

## Jump to a move
<!-- doc: id=replay.jump kind=task audience=player -->
<!-- relates: REPLAY-04 REPLAY-05 -->

In **Notation**, focus **Zug …**, type the move number and press Enter.
Focusing the field pauses playback. A successful jump clears the field.

| Input | Position shown |
| --- | --- |
| `12.` | After White's twelfth move |
| `12...` | After Black's twelfth move |
| `12` | After the first recorded move of turn 12, even if Black started |

Use three periods for Black. If the field shows an error, check the selected
text and the actual move list. Replace the input with an existing number.
The [Black-to-move example](#replay-worked-examples) explains an empty White cell.

## Resume after opening a menu
<!-- doc: id=replay.resume kind=task audience=player -->
<!-- relates: REPLAY-03 REPLAY-04 ABOUT-01 -->

While **Datei** or **Hilfe** is open, replay waits. Switch between them
without losing your position. Dismiss the last menu without choosing a
command to continue after a full interval. A stopped replay stays stopped.
Choosing a command or changing the game or position cancels automatic resumption.

If you opened [About NChess](#open-and-close-the-window),
close it with **Esc** or **Schließen** to return to the main window.
Check the game clock separately before resuming.

After using **Datei** or **Hilfe**, check the replay button in **Notation**.
If it reads **Abspielen** and the caption still says **Rückblick**, choose
**Abspielen** to continue from there. If you see **Aktuelle Stellung**,
select the earlier move first to avoid starting over.

[Player guide contents](#player-guide) · [Replay home](#inspect-a-position) · [Troubleshooting](OPERATIONS.md#troubleshooting-replay)

## Reviewing and practising a game
<!-- doc: id=game.practice kind=task audience=player -->
<!-- relates: UNDO-01 UNDO-02 -->

During a local computer game, **Zug zurücknehmen** returns to the start
of your last turn. It removes your move and the computer's reply if
already played. **Wiederholen** restores one decision at a time, including
the exact reply and both remaining times just before you took it back.
Both actions pause timed games until **Fortsetzen**. A pending reply
starts a fresh search once play resumes. Playing any legal move yourself
clears the remaining redo steps.

To practise from a specific turn, [jump to the move](#jump-to-a-move)
before choosing **Hier üben**. This also works after the game ends and when two people share
the board. Either option preserves the game and pauses a running clock.

- **In der Analyse üben** copies the played line and selects the position
  you were viewing. Play a different move there to create a variation.
  Save an edited study you want to keep before confirming its replacement.
- **Gegen Computer üben …** opens a temporary game without clocks against
  the built-in opponent. Choose either color. The default is the side to
  move. After mate or stalemate the dialog suggests the preceding playable
  position if available. Close the exercise to return to the original game.

Local game saves in format 2 retain the undo boundary and redo steps.
Opening a format 1 game leaves the file untouched. For a timed game the
loaded balances are the earliest known values. Untimed games can use the
whole recorded line. Older versions of NChess cannot open format 2 saves.

## Save a game
<!-- doc: id=checkpoints.save kind=task audience=player -->
<!-- relates: SAVE-01 SAVE-03 -->

1. Choose **Datei → Spielstand speichern**.
2. Select a writable folder and give the file a distinct name ending in
   `.nchess-state`. The suggested name is `Partie.nchess-state`.
3. If a save error appears, keep the current game open and try a fresh path.

To continue later, [reopen the game](#reopen-a-game).

## Reopen a game
<!-- doc: id=checkpoints.open kind=task audience=player -->
<!-- relates: SAVE-01 SAVE-02 -->

1. [Save](#save-a-game) any current game you want to keep.
2. Choose **Datei → Spielstand öffnen** and select the checkpoint.
3. Check the position and times. For an ongoing timed game choose
   **Fortsetzen** when ready to resume the clock.

If opening fails, preserve the original file and try a known good copy.

## Set up a position
<!-- doc: id=position.use kind=task audience=player -->
<!-- relates: FEN-01 FEN-02 -->

Use **Datei → FEN kopieren** to take the position currently shown. Use **FEN einfügen** or **Stellung bearbeiten** for a new setup. Review side to move, castling rights, en passant square and counters along with the pieces.

Choose play to start a new game with the existing game options or analysis for a new tree. Save your old work before switching. FEN describes a position. It cannot recover earlier repetition history or the players’ remaining times.

## Exchange games and variations
<!-- doc: id=pgn.use kind=task audience=player -->
<!-- relates: PGN-01 PGN-02 -->

Choose **Datei → PGN öffnen** for a file or **PGN einfügen** for clipboard text. Review the report and select the intended game. Open it in analysis and inspect a side line and a comment.

Use **PGN exportieren** or **PGN kopieren** with the correct tab active. The game supplies its played line and analysis supplies its tree. For a clock and redo history use **Spielstand speichern**.

## Edit a study and recover work
<!-- doc: id=study.use kind=task audience=player -->
<!-- relates: STUDY-01 STUDY-02 -->

Open **Analyse**. To start from the live game choose **Laufende Partie kopieren** and confirm. Select an earlier move and play an alternative. Add a comment and check which node owns it. Undo and redo the edit before returning to the main line.

Use **Bearbeiten → Dokument speichern unter …** for an explicit copy. **Autosicherung öffnen** retrieves the last recovery document. Inspect the tree before saving it under a new name.

## Interpret and retain a finding
<!-- doc: id=analysis.use kind=task audience=player -->
<!-- relates: EVAL-01 EVAL-02 -->

Select a study node. Use **Stellung** for this position or **Partie** for the game. Compare the candidate, score and continuation. Use **Stopp** to end a long calculation.

**Befund speichern** retains evidence. **Variante übernehmen** adds a playable line. A motif preview lets you inspect the sequence before adding anything. A mate score and a bounded evaluation have different meanings.

## Store games and import an optional download
<!-- doc: id=archive.use kind=task audience=player -->
<!-- relates: ARCH-01 ARCH-02 -->

In **Analyse → Bearbeiten** inspect the game tags before **Im Partiearchiv speichern**. Use **Partiearchiv durchsuchen** to reopen a document. Keep your original PGN until you have verified the local copy.

For your own completed standard games the optional Lichess dialog requests a selected UTC interval. Review what leaves the computer and confirm each request. Close to stop. Use local PGN when offline.

## Optional Lichess download
<!-- doc: id=archive.download kind=task audience=player -->
<!-- relates: ARCH-01 ARCH-02 -->

Use **Analyse → Bearbeiten → Eigene Lichess-Partien** for one UTC day or
hour of your own completed standard games. Check the [service terms](https://lichess.org/terms-of-service)
and [privacy information](https://lichess.org/privacy). Your public user
name, interval, standard game filters, client identification and connection
metadata go directly to Lichess only on your explicit request. No token,
password, purchase, proxy service operated by NChess or scheduled retry.
You manage your own account, permission, plan and connection costs.
Close the dialog to stop. PGN files continue to work offline.

Select another date or hour and confirm again to continue. Above 100
entries, narrow the interval or use your own permitted local PGN.
Wait at least a minute after HTTP 429 and respect a longer requested
delay. Only the retry deadline survives in `lichess.retry`. An interrupted
transfer may be requested again after the wait. Complete archive entries
survive interruption and are never overwritten by another download.

Use **Partiearchiv durchsuchen** for the imported main lines. Player names,
annotations and remote analysis are discarded. The source-derived document
ID and moves may still be linkable. Use only for personal review after play.
Do not redistribute the imported material. Remove unwanted archive files
under `archive` in the application data directory. Manage any independent
recovery files, private practice records and backups separately.

## Search by position
<!-- doc: id=archive.search kind=task audience=player -->
<!-- relates: FIND-01 FIND-02 -->

Use **Analyse → Bearbeiten → Stellung und Struktur suchen**. Compare the
analysis board with the root and successive main-line positions of local
`.nchess` files. Disable exact matching to compare only the checked
dimensions. The motif refers to the resulting check or the preceding
capture, castling or promotion. Dates use PGN prefixes. Time controls
require an exact tag. Missing values cannot satisfy a filled filter.

Search your archive or choose one separately authorized comparison or
reference directory. The latter open as independent copies with a fresh
identity. Permissions for private analysis, local indexing and sharing
must be assessed separately. Do not mix sources. Start with direct search.
For repeated searches or larger sets try the index. Each category has
one private `archive-N.positions` slot. Changes or corruption trigger a
rebuild. Use **Index löschen** after removing originals or when you no
longer need the index. Delete unwanted original documents separately and
also check any recovery files, exercise copies and personal backups.

## Exploring openings offline
<!-- doc: id=openings.explore kind=task audience=player -->
<!-- relates: BOOK-01 BOOK-02 -->

Open **Lehre** in a study or play moves there. **Aktuelle Stellung** shows
all matching names at this position. **Zuletzt erkannt** counts half-moves
since the last match on this line. An unknown line stays unnamed. The
dictionary contains 3,865 named positions. It works without a book file
or internet access. **Quellen und Prüfsumme** shows where the data came from.

Under **Einstellungen → Eröffnungsbuch oder PGN**, select a local file you
have permission to use. You can switch between these inputs.

| Selection | Observations in Lehre |
| --- | --- |
| Empty path | Four teaching games with synthetic results, for demonstration only |
| UTF-8 file ending in `.pgn` | Completed standard-start main lines in the file, first 12 half-moves, one observation per position and move per record |
| NChess `nchess-opening-book-1` file | Counts supplied by this index, with its source and selection label. Any names in the file supplement the dictionary. |

A selected file also supplies the built-in opponent's opening choices.
A personal PGN stays on this computer. Use a collection small enough for
the resulting index to fit in memory. Prepare large indexes separately.
The application reads the original file without changing it. Check the
source, license and data selection before use. Users are responsible for
their files and any further sharing.

If you have a trusted SHA-256, enter it before saving. Otherwise NChess
records the digest of the bytes you selected. A digest detects changes
and cannot establish authorship or permission. To replace a file at the
same path, enter the new digest or clear the SHA-256 field and save again.
The old selection stays active if importing or saving fails. After a
restart, an unavailable or changed pinned book triggers a message and
the labeled teaching sample in **Lehre**. Regular search remains available.
Save legacy unpinned settings once to pin the current version.

**S/R/N** gives wins, draws and losses for the side to move. Counts describe
only observed moves in the selected sample. A book may omit rare replies.
No percentages are inferred from incomplete totals. Select a move and
choose **Buchzug als Variante** to try it in the study.

Return to the position where a name last appeared to inspect the choices there. Try a candidate in a study to preserve your live game.

## Italian Game lesson
<!-- doc: id=training.italian kind=task audience=player -->
<!-- relates: ITAL-01 ITAL-02 -->

Open **Lehre → Italienisch üben …**. Choose Weiß or Schwarz and play a move.
Use **Hinweis** twice for progressively more concrete prompts. Each response
explains the plan or marks an untaught move as unreviewed. **Zum Ausgangspunkt**
lets you retry. **Frei weiterspielen** gives you both sides on the visible board.
**Nächste Aufgabe** cycles through three questions per side. The local
`italian.progress` file keeps each side's current question, first attempt and
hint level. Returning starts at that decision, discarding free play. The game,
study and exported PGNs are independent of this profile.

The [annotated study](../src/main/resources/de/neitzel/nchess/italian/lesson.pgn)
and [six decisions](../src/main/resources/de/neitzel/nchess/italian/lesson.properties)
by Konrad Neitzel · NChess are licensed under [CC BY 4.0](../licenses/CC-BY-4.0.txt).
Keep attribution, the source, license and change history when sharing.
The study illustrates one possible trap. Earlier moves allow alternatives.

## Tactical practice
<!-- doc: id=training.tactics kind=task audience=player -->
<!-- relates: TACT-01 TACT-02 -->

In **Lehre → Taktik üben …** filter by motif, difficulty or a previous
miss or hint. Identify the threat before moving, then compare the reply with the suggested plan. **Aufgabe aussetzen** removes an exercise from practice.
Select **Ausgesetzte Aufgaben anzeigen** to restore it. The history in
`tactics.progress` stays local. Mate in one accepts every mating move.
The levels describe the author's estimate of the calculation involved.
See the [original exercises](../src/main/resources/de/neitzel/nchess/tactics/lesson.properties)
and their [CC BY 4.0 license](../licenses/CC-BY-4.0.txt).

## Endgame practice
<!-- doc: id=training.endgames kind=task audience=player -->
<!-- relates: END-01 END-02 -->

Use **Lehre → Endspiele üben …** for opposition, pawn races, rook and
queen mates, Lucena and Philidor. Each decision is available from both
colors. The pawn tasks teach a motif or a possible line. The one-move
mates are checked exhaustively. Only the reviewed rook positions and
their mirrored equivalents carry the verified outcome. Play both sides
with **Frei weiterspielen**. Progress stays in `endings.progress`.

The half-move clock is shown separately from the positional goal.
**Tabelle prüfen** uses only the Fathom executable and Syzygy files
you configured and are entitled to use. No tables or tools are fetched.
A missing answer leaves the task available. A table result is for the
side to move and does not decide a repetition claim in a different game.
See the [original exercises](../src/main/resources/de/neitzel/nchess/endings/lesson.properties)
under [CC BY 4.0](../licenses/CC-BY-4.0.txt).

## Review your own completed game
<!-- doc: id=game.review kind=task audience=player -->
<!-- relates: REVIEW-01 REVIEW-02 -->

Open **Lehre → Partie auswerten**. Choose the finished local game or a
finished main line in the study, then your color. Imported results are
declarations. Only use games you know have ended and may analyze. Mark
one to three decisions and supply your own candidate in international SAN
before starting the internal engine. Only recorded local clock boundaries
support elapsed times. The increment is subtracted from the clock gain.

Each alternative gets up to two reply plies, 4,000 nodes and two seconds.
A suggestion is a comparison exercise. An immediate mate is verified by
legal play. A limited or incomparable search can leave the question open.
Closing the dialog cancels unfinished work. **Eigene Aufgaben öffnen**
revisits saved choices. Private positions, markers and findings stay in
`personal.tasks`, practice in `personal.progress`. Neither file belongs
in a course or a distribution. The original comments and variations remain
in the source game. See [review dates and privacy](#review-dates-and-privacy)
for scheduling and local backups.

## Review dates and privacy
<!-- doc: id=profile.privacy kind=task audience=player -->
<!-- relates: PROFILE-01 PROFILE-02 -->

Open **Lehre → Wiederholen und Profil**. New and overdue cards appear
once per decision. Uncheck the filter to inspect later dates or resume
paused questions. A first independent match schedules the next local
calendar date in three days, then seven, then twenty-one days. Another
early match cannot advance the schedule. A hint or missed objective
starts again tomorrow. A missed objective can be a sound move outside
the authored line. Confirmed avoidable mates have a separate count in
the personal exercise list. A pause hides a due card without changing
its date. Text edits retain progress, changed goals and solutions start
a separate history.

**Privat sichern** writes an unencrypted, verified copy to a fresh folder.
Use a private local destination. To restore with NChess closed, first
keep a copy of the current learning files, then put the backed-up profile
files in the same data directory. **Profil löschen** asks for confirmation
and deletes only the active learning files. It leaves independent backups
and games in place. No analytics, account or synchronization is involved.

## Exchange lessons offline
<!-- doc: id=training.exchange kind=task audience=player -->
<!-- relates: LESSON-01 LESSON-02 -->

Choose a variation in **Analyse**, move the cursor to its end, then open
**Lehre → Lernpaket erstellen oder öffnen**. For a new original lesson
enter a stable publisher and course ID, version, author, source and changes.
Use the drop-down to select the position before each solution. Enter a
unique objective ID, learning revision, one or more accepted answers in
international SAN separated by spaces, a question, a hint and an explanation.
Only the chosen path and these new fields enter the package. Inspect the
generated text and confirm your rights before saving. Only publish original
work that you can license under CC BY 4.0. Never copy a purchased course,
private account data, third-party annotations or a restricted position.

The new directory contains exactly three UTF-8 files with LF endings.
`lesson.pgn` is the reconstructed annotated game. `lesson.properties`
contains the source, rights, UCI paths, side, answers and PGN digest.
`worksheet.html` contains static diagrams, attribution and printable
solutions. It uses no remote assets. Keep the three files byte-exact.
Share the SHA-256 of the companion separately with evidence of permission.

The [player course](https://nchess.neitzel.de/#schachkurs) includes seven
optional opening worksheets in lessons 4–10 of the development edition.
Konrad Neitzel · NChess created the positions, questions, diagrams and
commentary for these exercises under [CC BY 4.0](../licenses/CC-BY-4.0.txt).
They ship separately on the course site. Unzip each package in its own
empty directory. Keep personal progress and account data out of shared copies.

For a received folder, use **Ordner überprüfen**. The first format accepts
one source per package, up to 50 questions, paths of at most 200 plies,
20 answers per question and at most 1 MiB per file. Unknown versions,
extra files, inconsistent rights and a changed worksheet are rejected.
Do not open an unverified HTML file directly. Confirm local use before
learning. Re-export requires independent review of the author's permission
and the exact companion digest from a trusted source. Neither a checkbox
nor a checksum establishes authorship. If permission is unclear, stop.
Progress stays in the private `lessons.progress` file, included in profile
backup and deletion. Reopen the same package to practice again. No imported
lessons or profiles are automatically published or synchronized.

## Check the desktop installation
<!-- doc: id=desktop.use kind=task audience=player -->
<!-- relates: APP-01 APP-02 -->

Keep the application bundle together. Start it with an isolated test profile for installation checks. Open a shared game and verify that the board, notation and application menus appear. Use **Über NChess** to inspect the running version and packaged notices. Review the report before sharing it.

## Open and close the window
<!-- doc: id=about.open kind=task audience=player -->
<!-- relates: ABOUT-01 ABOUT-02 REPLAY-04 -->

**A running game clock keeps counting down.** If a menu interrupts playback,
see [Resume after opening a menu](#resume-after-opening-a-menu).

1. Make the NChess main window active. On macOS, look at the top of the
   screen. On Windows and Linux, look above the toolbar in the window.
2. Choose **Hilfe → Über NChess**. The first tab shows the version beside
   the author's name. If the window was already open, NChess brings it
   forward. Select the first tab if another tab is still active.
3. Choose a tab for the task below. Use **Schließen** or **Esc** to close
   the window.

| Tab | What you can do |
| --- | --- |
| **Über NChess** | Read the version, visit **Webseite**, **Schachkurs** or **Quellcode auf GitHub**, or open the software and teaching licenses. |
| **Danksagungen** | Find contributors, libraries, data, runtime components, tools and optional services. |
| **Lizenzen** | [Read a local text](#read-a-license-offline) or select another document. |
| **Systeminformationen** | [Prepare a technical summary](#share-system-information) to share with support. |

If you cannot find the menu, [check the version and installation](OPERATIONS.md#troubleshooting-about-nchess).
The **Datei** menu is in the same bar. For example, choose
**Datei → Lehrpartie öffnen** to open the bundled teaching game.

## Read a license offline
<!-- doc: id=about.licenses kind=task audience=player -->
<!-- relates: ABOUT-03 ABOUT-04 -->

Start in the [About window](#open-and-close-the-window).

1. Open **Danksagungen** and find a contribution. Choose the **license**
   link, for example **CC0 1.0**. Choosing the **project name** opens an
   external site instead.
2. In **Lizenzen**, read the selected text. Use the list above it to
   choose another document. Its accessible name is **Lizenz oder Hinweis
   auswählen**. The list includes individual Java module notices and
   **Alle Hinweise und Quellen (Englisch)**.
3. For the application's own terms, return to **Über NChess** and choose
   the software license under **Eigene Inhalte**.

Some items show a terms label or an external link only. External sites,
including **Nutzungsbedingungen** and **Datenschutz bei Lichess**, may need
a connection.

If a local text is unavailable, try the NChess software license. Record
the missing title, error, NChess version and operating system. Keep private
engine and game information out of screenshots. Save your work and keep
your data files. Never delete them to repair a bundled text. See
[About troubleshooting](OPERATIONS.md#troubleshooting-about-nchess) for the next step.

In a complete desktop delivery, source archives are separate from the
launcher. See [accompanying sources](../README.md#sources-accompanying-desktop-packages).

## Share system information
<!-- doc: id=about.share kind=task audience=player -->
<!-- relates: ABOUT-05 -->

Start in the [About window](#open-and-close-the-window).

1. After changing the engine choose **Hilfe → Über NChess** again or
   **Aktualisieren** on **Systeminformationen**. The report stays as shown
   until you refresh it. The selected tab stays open.
2. Choose **Systeminformationen** and review the **Installation** summary.
   It contains software and operating system versions, processor architecture,
   the playing and analysis engines and opening dictionary information.
3. Choose **Systeminformationen kopieren**. Look for **Systeminformationen
   kopiert**. This replaces the contents of your system clipboard.
4. Paste into a private draft, check the text and decide whether to send it.
   A screenshot can expose the local engine name or response after
   **Nur hier sichtbar**. The copy button excludes that label.

For example, if you selected an external analysis engine, the summary
includes these two lines. The first names the built-in opponent.
The second tells support which kind of engine you selected for analysis.

```text
Spielgegner · NeitzelLib Referenzengine
Analyse · Externe UCI-Engine ausgewählt
```

If you see **Kopieren nicht möglich**, the copy failed. The clipboard may
still contain something else. Retry or type the necessary version details
manually. Do not send an unchecked paste.

[Player guide contents](#player-guide) · [About and platform menus](#open-and-close-the-window) · [Report fields and clipboard](DEVELOPMENT.md#support-report) · [Troubleshooting](OPERATIONS.md#troubleshooting-about-nchess)

## Appendix

1. [Replay examples](#replay-worked-examples)
2. [Replay troubleshooting](OPERATIONS.md#troubleshooting-replay)
3. [About troubleshooting](OPERATIONS.md#troubleshooting-about-nchess)

## Examples and terminology

### About NChess and platform menus overview

**Development version 1.0.1-SNAPSHOT** · Checked 19 December 2026 against
[7259761](https://github.com/kneitzel/NChess/tree/725976148c7b2646aae9b52fc538a1eb50baf4d6).
The [1.0.0 release](https://github.com/kneitzel/NChess/blob/v1.0.0/README.md)
predates this window. This chapter covers About and the placement of
**Datei** and **Hilfe**. It does not specify the individual file commands.

Players can identify their installation, find the people and projects behind
NChess, read local notices and prepare a report for support. Maintainers use
one catalogue for the German application and the English acknowledgements.

### Local game checkpoints overview

A checkpoint saves the played game and its clock state on this computer.
PGN exchange, the engine process and the active replay cursor are outside this scope.

### Replaying a game overview

**Development version 1.0.1-SNAPSHOT** · Checked 19 December 2026 against
[7259761](https://github.com/kneitzel/NChess/tree/725976148c7b2646aae9b52fc538a1eb50baf4d6).

In **Notation**, a player can inspect positions in an ongoing or finished
local game. The move list and board follow the selected position. The
original game keeps its moves, result and time control. The separate
[practice and takeback commands](#reviewing-and-practising-a-game),
study variations and engine previews are outside this chapter.

### About terms and boundaries

- [Replay and the game clock](#replay-terms-and-boundaries)
  have separate controls. Check the clock before reading during a game.
- The **playing engine** is the built-in opponent. The **analysis engine**
  may be an external program. The report describes these separately.
- A **credit** describes a contribution. A **local document** contains an
  original text. One credit may reference several documents, several credits
  may share one and a tool may have only a terms label or an external link.
- The **support report** is the block of text offered for copying. It excludes
  the separate label beginning **Nur hier sichtbar**.

### About worked examples

**A license without a connection.** Start with a working installation and no
network. In **Danksagungen**, activate **CC0 1.0**. **Lizenzen** becomes
active and displays the text from the installation. Choosing a project name
instead requests the browser. The browser may need a connection.

**A missing runtime document.** Select an entry whose runtime file is absent.
The viewer reports that the text is unavailable. Selecting the NChess software
license should still work if the application archive is intact. Follow the
[recovery procedure](OPERATIONS.md#recover-from-a-missing-text) before treating
the installation as complete.

**A changed engine.** Open About with internal analysis selected, change
the selection and invoke About again. The existing window now reports
the new selection. You can also use **Aktualisieren**. The private engine
name stays outside the [copied report](DEVELOPMENT.md#support-report).

### Checkpoints worked example

The clock test gives each player ten seconds and a two-second increment.
White spends three seconds on **1. e4** and has nine left. Black spends
two seconds before the save. After a simulated day away the position
still has Black to move with eight seconds remaining. After resuming and
spending one second on **1... e5**, Black has nine seconds left.

See [verification by rule](VERIFICATION.md#checkpoints-checks) for the distinction between model and UI evidence.

### Replay terms and boundaries

- A **half-move** (ply) is one move by one side. A numbered turn can
  contain two half-moves. A game can start with Black or end after White.
- The **current position** is the latest position of the played game,
  even after the game ends. **Review** displays an earlier position.
- **Replay** advances the review automatically. Its interval controls
  how long a position is shown. The **game clock** measures each player's
  remaining time in a timed game.

### Replay worked examples
<!-- doc: id=replay.examples kind=example audience=player,reviewer -->
<!-- relates: REPLAY-02 REPLAY-03 REPLAY-05 REPLAY-06 -->

**A timed game.** After `1. e4 e5 2. Nf3 Nc6`, select `1...`. The board
shows the position after Black's first move. White's live clock continues
to count down. Start replay and two steps later the board is current
again, assuming neither player added a move.

**Black starts on turn 42.** In a game starting with `42... Kd7 43. O-O Kc6`,
`42` and `42...` both reach the position after Black's first move. Entering
`42.` fails because the game contains no White move on that turn. Selecting
`43...` returns to the current position.
