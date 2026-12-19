# NChess by Konrad Neitzel

NChess is a JavaFX desktop application for standard chess. It uses
NeitzelLib's `de.neitzel.lib:chess` module for rules and algorithms and
`de.neitzel.lib:chessfx` for the board and move input. Start a game against
a local player or the built-in computer and watch the live notation. A new
game can start from the normal setup or a supplied FEN.

The Analyse tab edits an independent game tree. Its Bearbeiten menu opens
and saves native documents, edits game tags, searches the local archive and
restores the latest automatic recovery file. The default data directory is
`~/.nchess`. It can be changed through the JVM property `nchess.dataDir`.

See [source review and publication requirements](RIGHTS.md) before sharing changes.

**Development handbook · 1.0.1-SNAPSHOT**

[Formats and recovery](docs/README.md#choose-the-right-format) ·
[Rules, implementation and tests](docs/README.md#functional-specification) ·
[Browse by capability](docs/README.md#by-capability) ·
[Browse by handbook](docs/README.md#by-handbook) ·
[Player guide](docs/README.md#player-guide)

For version 1.0.0, use the [release guide](https://github.com/kneitzel/NChess/blob/v1.0.0/README.md).

## Moving a piece
<!-- doc: id=board.move kind=task audience=player -->
<!-- relates: BOARD-01 BOARD-02 -->

In a game or an editable study, drag a piece to a marked square or click
the source and destination in turn. Press Escape to cancel a drag. Dropping
outside the board or on an illegal square leaves the position unchanged.
With keyboard focus on the board, use the arrow keys to navigate, then
Enter or Space to select the piece and again to choose a destination.
For promotion, choose a piece in the dialog or press Q, R, B or N.

To look back without taking a move back, [inspect a position in Notation](docs/replay/guide.md#inspect-a-position).

## Replaying a game

**A running clock continues during replay.** In **Notation**, you can
[inspect a position](docs/replay/guide.md#inspect-a-position),
[play and pause](docs/replay/guide.md#play-and-pause),
[jump to a move](docs/replay/guide.md#jump-to-a-move) or
[resume after opening a menu](docs/replay/guide.md#resume-after-opening-a-menu).

See [replay rules and examples](docs/replay/README.md),
[the playback timer](docs/replay/implementation.md#cursor-and-timer) and
[checks by rule](docs/replay/operations.md#verification-by-rule).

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

### Board verification
<!-- doc: id=board.checks kind=evidence audience=developer,reviewer -->

See [navigation tests](src/test/java/de/neitzel/nchess/NavigationTest.java)
and [packaged UI checks](src/main/java/de/neitzel/nchess/DesktopChecks.java).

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

To practise from a specific turn, [jump to the move](docs/replay/guide.md#jump-to-a-move)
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

### Practice implementation and tests
<!-- doc: id=game.practice-code kind=implementation audience=developer,reviewer -->

See the [session](src/main/java/de/neitzel/nchess/LocalGameSession.java),
[turn history](src/main/java/de/neitzel/nchess/TurnHistory.java) and
[timed examples](src/test/java/de/neitzel/nchess/TakebackTest.java).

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

### Reproducing the dictionary
<!-- doc: id=openings.rebuild kind=implementation audience=developer -->

Use the five unchanged original TSV files from the
[reviewed revision](https://github.com/lichess-org/chess-openings/tree/48a8c0e733facfdc9a3723fe882e51ec28014074).
From NChess with the sibling chess module built, run the
[offline generator](scripts/BuildOpeningNames.java) against that directory.
It verifies each SHA-256 and replays each legal line. Compare a new output
file with the resource before considering any update.

```sh
java -cp ../NeitzelLib/chess/target/classes scripts/BuildOpeningNames.java "$tables" "$output"
cmp "$output" src/main/resources/de/neitzel/nchess/opening-names.book
```

See the [source selection](src/main/java/de/neitzel/nchess/LocalBook.java),
[offline tests](src/test/java/de/neitzel/nchess/LocalBookTest.java) and
[CC0 provenance](THIRD-PARTY-NOTICES.md#distributed-components).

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

The [annotated study](src/main/resources/de/neitzel/nchess/italian/lesson.pgn)
and [six decisions](src/main/resources/de/neitzel/nchess/italian/lesson.properties)
by Konrad Neitzel · NChess are licensed under [CC BY 4.0](licenses/CC-BY-4.0.txt).
Keep attribution, the source, license and change history when sharing.
The study illustrates one possible trap. Earlier moves allow alternatives.

## Tactical practice
<!-- doc: id=training.tactics kind=task audience=player -->
<!-- relates: TACT-01 TACT-02 -->

In **Lehre → Taktik üben …** filter by motif, difficulty or a previous
miss or hint. **Aufgabe aussetzen** removes an exercise from practice.
Select **Ausgesetzte Aufgaben anzeigen** to restore it. The history in
`tactics.progress` stays local. Mate in one accepts every mating move.
The levels describe the author's estimate of the calculation involved.
See the [original exercises](src/main/resources/de/neitzel/nchess/tactics/lesson.properties)
and their [CC BY 4.0 license](licenses/CC-BY-4.0.txt).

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
See the [original exercises](src/main/resources/de/neitzel/nchess/endings/lesson.properties)
under [CC BY 4.0](licenses/CC-BY-4.0.txt).

## About NChess

[Find About on your platform](docs/about/guide.md#open-and-close-the-window) ·
[Read a license offline](docs/about/guide.md#read-a-license-offline) ·
[Share system information](docs/about/guide.md#share-system-information) ·
[Troubleshoot the installation](docs/about/operations.md#troubleshooting)

The [bilingual catalogue](src/main/resources/de/neitzel/nchess/credits.tsv)
also supplies the English tables. See the [functional specification](docs/about/README.md),
[implementation reference](docs/about/implementation.md) and
[catalogue maintenance instructions](RIGHTS.md#maintaining-credits).

## Acknowledgements and licenses

NChess code, tests, scripts and technical documentation by Konrad Neitzel
are available under the [MIT License](LICENSE.md). The annotated
[teaching game](src/main/resources/de/neitzel/nchess/teaching-game.pgn)
is a learning resource under [CC BY 4.0](licenses/CC-BY-4.0.txt).
Credit Konrad Neitzel · NChess, link to the source and license, and indicate
changes when sharing it. Only standalone original datasets explicitly marked
[CC0 1.0](licenses/CC0-1.0.txt) carry that dedication. These terms apply to
our own rights only. They do not relicense user files, third-party components
or grant rights to project names or marks.

When contributing, confirm that you may submit the material under the terms
for its category. Identify third-party sources and their licenses separately.

See the [acknowledgements and third-party notices](THIRD-PARTY-NOTICES.md#acknowledgements)
for the people and projects behind NChess, their contributions and the
license texts supplied with the desktop application. Users obtain their
own licenses for optional engines, databases and services and are
responsible for their accounts, fees and permitted use. NChess works offline.

### Sources accompanying desktop packages
<!-- doc: id=packages.sources kind=reference audience=operator,developer -->

Keep the two source archives with the matching desktop image. Open
`sources/jdk/openjdk-sources.zip` and `sources/openjfx/openjfx-sources.zip`
with a ZIP64 reader. Each contains a README, the source files and licenses,
and a `BUILD.json` identifying the binary hashes and source inputs. Reading
the sources requires no account or internet connection. A local Maven build
creates a development image only. The source archives are prepared separately
and require review before distribution.

Thank you to [Eclipse Adoptium](https://github.com/adoptium/temurin25-binaries/releases/tag/jdk-25.0.5.1%2B2)
for Temurin 25.0.5.1+2 on macOS ARM64, Linux ARM64 and Windows x64, and
for the [build scripts](https://github.com/adoptium/temurin-build/tree/8d9fd6fa96e5066571a13823b07c2934e5958d8b).
The [OpenJFX source tree](https://github.com/openjdk/jfx27u/tree/27.0.1.1-ga)
includes the [Gradle wrapper](https://github.com/gradle/gradle/tree/v9.2.0).
Keep their separate licenses and notices with the sources.

## Build and launch

Use JDK 25 and the included Maven Wrapper. For desktop review builds, set
`JAVA_HOME` to Eclipse Temurin 25.0.5.1+2 for the target platform before
starting Maven. On macOS use the JDK bundle's `Contents/Home` directory.
The earlier Homebrew runtime referenced libraries outside the application.
Check the Maven JVM with `./mvnw --version` before building.

NChess resolves NeitzelLib 1.0.12 from the configured Maven registry.
Run `./mvnw clean verify javadoc:test-javadoc` from the NChess checkout.
To build both projects from source, use the matching release tags and an
isolated development repository. Check that the library checkout is v1.0.12 before installing. Start in the directory containing both checkouts.

```sh
chess_repo="$PWD/.maven-chess"
cd NeitzelLib
./mvnw -Dmaven.repo.local="$chess_repo" -pl chess,chessfx -am install
cd ../NChess
./mvnw -Dmaven.repo.local="$chess_repo" clean verify javadoc:test-javadoc
```

The default `package` phase creates a self-contained application image under `target/app/`.
On macOS this can be launched as follows.

```sh
./target/app/NChess.app/Contents/MacOS/NChess
./target/app/NChess.app/Contents/MacOS/NChess --smoke-test
```

For a macOS portability check, run
`./scripts/verify-macos-image.sh target/app/NChess.app target/mac-review`
with a new output directory. It relocates the image, checks dynamic library
paths and starts it under a sandbox that denies Homebrew access and outbound
TCP and UDP connections. Keep the output private.

The smoke check opens the native window, checks the title
`NChess von Konrad Neitzel`, verifies the initial position and
all 64 cells, drags pieces in live play and study mode, completes a local
game and validates the bundled teaching
study, annotated PGN and native document round-trip. On Linux, run
`./target/app/NChess/bin/NChess --smoke-test` with a display, for example
through `xvfb-run -a`. On Windows, build with `mvnw.cmd` and run the
acceptance script from an elevated PowerShell 7 session with Windows
Defender Firewall enabled.

```powershell
.\scripts\verify-windows-image.ps1 -Image .\target\app\NChess -Evidence .\target\windows-acceptance
```

The script launches a relocated copy with inbound and outbound traffic
blocked for the packaged executables. It saves the launch result and package
inventory in the evidence directory and removes its temporary firewall rules
afterward. The launcher accepts `--smoke-result=<path>` together with
`--smoke-test` to write a success report to a new file.

Use “Datei → Lehrpartie öffnen” to follow the offline example. The local
image includes [the dependency and asset notices](THIRD-PARTY-NOTICES.md).

To launch the development build without packaging,
run `./mvnw -Dmaven.repo.local="$chess_repo" javafx:run`.

[JavaFX 27 requirements](https://openjfx.io/highlights/27/) ·
[Java SE support roadmap](https://www.oracle.com/java/technologies/java-se-support-roadmap.html)

### Windows x64 with a local JDK and JavaFX

The complete Windows package includes Microsoft DLLs in both Temurin and
the JavaFX graphics JAR. The project owner accepted the remaining uncertainty
about redistribution rights for the 96 recorded copies. The distribution
check reports this as a notice for the matching versions and files only.
Keep the build cache private. Every release still requires review of the
actual image, matching sources and [separate approval](RIGHTS.md#delivery-hold).
See Microsoft's [Visual C++ requirements](https://learn.microsoft.com/en-us/cpp/windows/redistributing-visual-cpp-files?view=msvc-170)
and [Windows SDK terms](https://learn.microsoft.com/en-us/legal/windows-sdk/license).

For local use, obtain the JDK from [Eclipse Adoptium](https://adoptium.net/)
and let Maven resolve the dependencies on your own machine. The initial
build needs access to the repositories unless all inputs are cached.
From the shared workspace, with `JAVA_HOME` pointing to the x64 JDK,
build both projects in PowerShell using the same Maven repository.

```powershell
$repo = Join-Path $PWD '.maven-chess'
Set-Location NeitzelLib
.\mvnw.cmd "-Dmaven.repo.local=$repo" -pl 'chess,chessfx' -am install
if ($LASTEXITCODE) { throw 'Library build failed' }
Set-Location ..\NChess
.\mvnw.cmd "-Dmaven.repo.local=$repo" clean verify
if ($LASTEXITCODE) { throw 'NChess build failed' }
```

To run offline using the three project JARs, stay in the NChess checkout.
Keep the five external JARs in the local repository. The following command
uses the JDK directly and does not start Maven or the bundled launcher.

```powershell
$fx = @('base','graphics','controls') | ForEach-Object {
    Join-Path $repo "org/openjfx/javafx-$_/27.0.1.1/javafx-$_-27.0.1.1-win.jar"
}
$cp = @(
    '..\NeitzelLib\chess\target\chess-1.0.12.jar'
    '..\NeitzelLib\chessfx\target\chessfx-1.0.12.jar'
    'target\nchess-1.0.0.jar'
    (Join-Path $repo 'org/slf4j/slf4j-api/2.0.20/slf4j-api-2.0.20.jar')
    (Join-Path $repo 'org/jetbrains/annotations/26.1.0/annotations-26.1.0.jar')
)
& "$env:JAVA_HOME\bin\java.exe" --module-path ($fx -join ';') --add-modules=javafx.controls `
    --enable-native-access=javafx.graphics -cp ($cp -join ';') de.neitzel.nchess.NChess
```

For a launch check append `--smoke-test` to the last line. The local JDK and
JavaFX can still load Microsoft libraries. Leave the vendor archives intact.
This alternative local launch does not create a reviewed desktop package.

### Review your own completed game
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

### Review dates and privacy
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

### Optional Lichess download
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

### Search by position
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

### Exchange lessons offline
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
commentary for these exercises under [CC BY 4.0](licenses/CC-BY-4.0.txt).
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

### Window and launcher artwork

Run `java scripts/DrawIcon.java` from this directory to render the knight
from the [original geometry](scripts/DrawIcon.java). The PNG under
`src/main/resources` is the JavaFX window icon. The files under `icons/`
supply jpackage with ICNS on macOS, ICO on Windows and PNG on Linux.
[Artwork credit and terms](THIRD-PARTY-NOTICES.md#application-artwork).

### Source archive tools

The startup scripts use [Apache Maven Wrapper 3.3.4](https://github.com/apache/maven-wrapper/tree/maven-wrapper-3.3.4)
(only-script). The command file has different line endings. There are no
functional script changes. The project selects Maven 3.9.11. Retain the
[Apache 2.0 license](.mvn/wrapper/LICENSE.txt), [notices](.mvn/wrapper/NOTICE.txt)
and script headers with the wrapper. Maven and local build caches are separate.
