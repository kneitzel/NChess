# NChess

NChess is a JavaFX desktop application for standard chess. It uses
NeitzelLib's `chess` module for rules and algorithms and its `chessfx`
module for the board and move input. Start a game against a local player or
the built-in computer and watch the live notation. A new game can start from
the normal setup or a supplied FEN.

The Analyse tab edits an independent game tree. Its Bearbeiten menu opens
and saves native documents, edits game tags, searches the local archive and
restores the latest automatic recovery file. The default data directory is
`~/.nchess`. It can be changed through the JVM property `nchess.dataDir`.

## Build and launch

Use JDK 25 and the included Maven Wrapper. Both development checkouts use
the same library snapshot and JavaFX patch version. Install the two library
modules into a development Maven repository and build NChess with the same
repository. Use an absolute path for `chess_repo`.

```sh
chess_repo="$PWD/.maven-chess"
cd NeitzelLib
./mvnw -Dmaven.repo.local="$chess_repo" -pl chess,chessfx -am install
cd ../NChess
./mvnw -Dmaven.repo.local="$chess_repo" clean verify javadoc:test-javadoc
```

The example starts from the shared Java workspace. The default `package`
phase creates a self-contained application image under `target/app/`.
On macOS this can be launched as follows.

```sh
./target/app/NChess.app/Contents/MacOS/NChess
./target/app/NChess.app/Contents/MacOS/NChess --smoke-test
```

The smoke check opens the native window, verifies the initial position and
all 64 cells, plays a complete local game and validates the bundled teaching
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
