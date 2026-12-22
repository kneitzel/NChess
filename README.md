# NChess by Konrad Neitzel

[Product specification](docs/SPECIFICATION.md) · [Verification](docs/VERIFICATION.md) · [Handbooks](docs/README.md)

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
[Browse by handbook](docs/README.md) ·
[Player guide](docs/USER_GUIDE.md#player-guide)

For version 1.0.0, use the [release guide](https://github.com/kneitzel/NChess/blob/v1.0.0/README.md).

## Moving a piece

[Move by mouse or keyboard and choose a promotion piece](docs/USER_GUIDE.md#moving-a-piece)

## Replaying a game

**A running clock continues during replay.** In **Notation**, you can
[inspect a position](docs/USER_GUIDE.md#inspect-a-position),
[play and pause](docs/USER_GUIDE.md#play-and-pause),
[jump to a move](docs/USER_GUIDE.md#jump-to-a-move) or
[resume after opening a menu](docs/USER_GUIDE.md#resume-after-opening-a-menu).

See [replay rules and examples](docs/USER_GUIDE.md#inspect-a-position),
[the playback timer](docs/DEVELOPMENT.md#cursor-and-timer) and
[checks by rule](docs/VERIFICATION.md#replay-checks).

## Drawing on the board

[Mark squares and draw temporary arrows](docs/USER_GUIDE.md#drawing-on-the-board)

## Reviewing and practising a game

[Take back a move or practise a different line](docs/USER_GUIDE.md#reviewing-and-practising-a-game)

## Exploring openings offline

[Explore book moves and interpret the sample counts](docs/USER_GUIDE.md#exploring-openings-offline)

## Italian Game lesson

[Practise the six decisions in the Italian Game](docs/USER_GUIDE.md#italian-game-lesson)

## Tactical practice

[Solve a tactic and review your first attempt](docs/USER_GUIDE.md#tactical-practice)

## Endgame practice

[Compare the plan for each side](docs/USER_GUIDE.md#endgame-practice)

## Review your own completed game

[Select a decision and compare alternatives](docs/USER_GUIDE.md#review-your-own-completed-game)

## Review dates and privacy

[Check due dates and manage local progress](docs/USER_GUIDE.md#review-dates-and-privacy)

## Optional Lichess download

[Choose what to download and where to store it](docs/USER_GUIDE.md#optional-lichess-download)

## Search by position

[Find a position and manage the local index](docs/USER_GUIDE.md#search-by-position)

## Exchange lessons offline

[Create and open a portable lesson package](docs/USER_GUIDE.md#exchange-lessons-offline)

## About NChess

[Find About on your platform](docs/USER_GUIDE.md#open-and-close-the-window) ·
[Read a license offline](docs/USER_GUIDE.md#read-a-license-offline) ·
[Share system information](docs/USER_GUIDE.md#share-system-information) ·
[Troubleshoot the installation](docs/OPERATIONS.md#troubleshooting-about-nchess)

The [bilingual catalogue](src/main/resources/de/neitzel/nchess/credits.tsv)
also supplies the English tables. See the [functional specification](docs/USER_GUIDE.md#open-and-close-the-window),
[implementation reference](docs/DEVELOPMENT.md#menu-and-window-lifecycle) and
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
