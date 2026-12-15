# Third-party notices

## Acknowledgements

<!-- Generated from credits.tsv by scripts/check-nchess-rights write-credits -->

Thank you to the people and projects who make it possible to play, study and build NChess.

### Project

| Project | Version | Contribution | Terms and notices |
| --- | --- | --- | --- |
| [NChess](https://github.com/kneitzel/NChess) | – | Konrad Neitzel develops the application and its technical documentation. | MIT · [LICENSE.md](LICENSE.md) |
| [NChess · Schachkurs](https://nchess.neitzel.de/#schachkurs) | – | Konrad Neitzel created the knight icon, original lessons, exercises and annotated game. | CC BY 4.0 · [CC-BY-4.0.txt](licenses/CC-BY-4.0.txt) |

### Application

| Project | Version | Contribution | Terms and notices |
| --- | --- | --- | --- |
| [NeitzelLib](https://github.com/kneitzel/NeitzelLib/releases/tag/v1.0.12) | 1.0.12 | The chess and chessfx modules provide the rules, engine, analysis and interactive board. | MIT · [NeitzelLib-MIT.txt](licenses/NeitzelLib-MIT.txt) |
| [Lichess Chess Openings](https://github.com/lichess-org/chess-openings/tree/48a8c0e733facfdc9a3723fe882e51ec28014074) | 48a8c0e | Contributors supplied the opening names, ECO codes and move sequences for the offline dictionary. | CC0 1.0 · [CC0-1.0.txt](licenses/CC0-1.0.txt) |
| [OpenJFX](https://github.com/openjdk/jfx27u/tree/27.0.1.1-ga) | 27.0.1.1 | JavaFX provides the controls, graphics and window system. | GPLv2 + Classpath Exception · [OpenJFX-GPL-2.0-Classpath.txt](licenses/OpenJFX-GPL-2.0-Classpath.txt), [ADDITIONAL_LICENSE_INFO](licenses/openjfx-notices/ADDITIONAL_LICENSE_INFO), [ASSEMBLY_EXCEPTION](licenses/openjfx-notices/ASSEMBLY_EXCEPTION) |
| [JetBrains Java Annotations](https://github.com/JetBrains/java-annotations) | 26.1.0 | NeitzelLib uses these annotations to document Java contracts. | Apache 2.0 · [JetBrains-Annotations-Apache-2.0.txt](licenses/JetBrains-Annotations-Apache-2.0.txt) |
| [SLF4J API](https://www.slf4j.org/) | 2.0.20 | NeitzelLib uses this interface for logging. | MIT · [SLF4J-MIT.txt](licenses/SLF4J-MIT.txt) |

### Runtime

| Project | Version | Contribution | Terms and notices |
| --- | --- | --- | --- |
| [OpenJDK](https://openjdk.org/) | 25 | The Java runtime executes NChess. See the individual module notices for exceptions and additional terms. | GPLv2 + Classpath Exception · `legal/java.base/LICENSE`, `legal/java.base/ADDITIONAL_LICENSE_INFO`, `legal/java.base/ASSEMBLY_EXCEPTION` |
| [Eclipse Temurin](https://github.com/adoptium/temurin25-binaries/releases/tag/jdk-25.0.5.1%2B2) | 25.0.5.1+2 | Eclipse Adoptium supplies the JDK used for the reviewed desktop builds. Local builds may differ. | OpenJDK · `legal/java.base/LICENSE` |
| [FreeType](https://freetype.org/license.html) | 2.15.0 | Temurin uses FreeType to render fonts. The hash implementation has a separate MIT notice. | GPLv2 · MIT · `legal/java.desktop/freetype.md` |
| [Independent JPEG Group](https://www.ijg.org/) | – | This software is based in part on the work of the Independent JPEG Group. | IJG · [jpeg_fx.md](licenses/openjfx-notices/jpeg_fx.md), `legal/java.desktop/jpeg.md` |
| [GCC](https://gcc.gnu.org/) | 14.2.0 | OpenJFX includes notices for the GCC runtime libraries. | GPLv3 + GCC Runtime Library Exception · [gcc.md](licenses/openjfx-notices/gcc.md) |
| [Mesa](https://mesa3d.org/) | 21.0.3 | Mesa contributes graphics code covered by the OpenJFX notices. | Mesa · [mesa3d.md](licenses/openjfx-notices/mesa3d.md) |
| [PipeWire](https://pipewire.org/) | 1.3.81 | OpenJFX uses PipeWire headers for Linux desktop integration. | MIT · [pipewire.md](licenses/openjfx-notices/pipewire.md) |

### Development

| Project | Version | Contribution | Terms and notices |
| --- | --- | --- | --- |
| [Apache Maven Wrapper](https://maven.apache.org/wrapper/) | 3.3.4 | The wrapper launches Maven to build the application from source. | Apache 2.0 |
| [Project Lombok](https://projectlombok.org/) | 1.18.48 | Lombok generates Java code at compile time. | MIT |
| [JUnit Jupiter](https://github.com/junit-team/junit-framework) | 6.1.3 | JUnit runs the automated application tests. | EPL 2.0 |
| [Lichess Tablebase](https://github.com/lichess-org/lila-tablebase) | – | The service helped verify two rook endings during development. No table files are included. | Lichess (API) |

### Optional

| Project | Version | Contribution | Terms and notices |
| --- | --- | --- | --- |
| [Lichess](https://lichess.org/api#tag/Games/operation/apiGamesUser) | – | Players can request their own completed games. The opening data license does not apply to API responses. | Lichess (API) |

<!-- End of generated credits -->

Runtime paths beginning with `legal/` refer to the Java installation. See the
module notices for third-party terms and the exact scope of exceptions.
Development tools and optional services are separate from the desktop payload.

- [Lichess](https://lichess.org/) provides the optional [personal game
  export](https://lichess.org/api#tag/Games/operation/apiGamesUser).
  NChess is independent. No API responses are bundled. The
  [terms](https://lichess.org/terms-of-service), [privacy policy](https://lichess.org/privacy)
  and [fair play rules](https://lichess.org/page/fair-play) apply separately.
  The opening dictionary license does not cover user accounts or API responses.

## NChess licensing

The [MIT License](LICENSE.md) covers our software and technical documentation.
The [endgame exercises](src/main/resources/de/neitzel/nchess/endings/lesson.properties)
by Konrad Neitzel · [NChess](https://nchess.neitzel.de/) are licensed under
[CC BY 4.0](licenses/CC-BY-4.0.txt). The rook tasks use the project's own
Lucena and Philidor examples in both orientations. No table files, engine
or third-party annotations are included with these exercises.

The six [original tactical exercises](src/main/resources/de/neitzel/nchess/tactics/lesson.properties)
by Konrad Neitzel · [NChess](https://nchess.neitzel.de/) are licensed under
[CC BY 4.0](licenses/CC-BY-4.0.txt). No third-party puzzle export is included.

The Italian Game study and exercises in `italian/lesson.pgn` and
`italian/lesson.properties` are original teaching material by Konrad Neitzel ·
[NChess](https://nchess.neitzel.de/) under [CC BY 4.0](licenses/CC-BY-4.0.txt).
Revision 1 adds alternative continuations and exercises for both sides to
the project's December 13 study. No game records or third-party annotations
are included. Retain the source, credit, license and indication of changes.

The annotated teaching game by Konrad Neitzel · NChess is licensed under
[CC BY 4.0](licenses/CC-BY-4.0.txt). Its PGN headers identify the source
and license. When sharing, retain the attribution, link to the license
and identify changes. [CC0 1.0](licenses/CC0-1.0.txt) applies to explicitly
marked data only. The components below retain their respective terms.

## Distributed components

See [Acknowledgements](#acknowledgements) for versions and license texts.
The runtime's `release` file identifies the actual Java version and modules.

Upstream sources and release history are available from the
[OpenJFX 27 update project](https://github.com/openjdk/jfx27u),
[OpenJDK 25 update project](https://github.com/openjdk/jdk25u),
[JetBrains annotations project](https://github.com/JetBrains/java-annotations),
and [SLF4J archives](https://www.slf4j.org/download.html).
Retain these notices and the vendor-specific corresponding source for the
versions and binaries used when distributing the combined application image.

The small built-in opening set (`teaching-openings.pgn`) contains original
illustrative PGN, with synthetic outcomes used to demonstrate book counts.
It follows the NeitzelLib MIT license. The three example labels use the
[CC0 Lichess opening reference](https://github.com/lichess-org/chess-openings).

The separate `opening-names.book` resource contains English names and ECO
codes indexed by the final positions of lines from `a.tsv` through `e.tsv`.
Lichess opening contributors dedicate their curation under
[CC0](https://github.com/lichess-org/chess-openings/blob/48a8c0e733facfdc9a3723fe882e51ec28014074/README.md#copyright).
The [dedication text](licenses/CC0-1.0.txt) is included. Reviewed on 2026-12-14.
SHA-256 of the converted resource is
`8e2a9bc0c7f525f3841746ab4c2d9eaa20a3639cbac8ec842c1c3aa68b01e05c`.
This dictionary contains no game outcomes or third-party annotations.
Opening names identify lines of play and imply no endorsement.

The chess-piece outlines are original JavaFX shape coordinates in
`chessfx` and follow the NeitzelLib MIT license. Coordinate labels use
the platform font and ASCII characters.

The two rook endgame examples were composed for NeitzelLib. Thank you to
the [Lichess tablebase team](https://github.com/lichess-org/lila-tablebase)
for the service used during development to check the outcome after each move.
No tablebase files or study annotations are bundled.

Larger opening databases, external UCI engines, NNUE models, Fathom and
Syzygy table files are installed and licensed separately by their users.
The Maven wrapper is a development tool with its Apache Software Foundation
license header. The generated runtime image contains the items listed in
the runtime section.

The bundled annotated teaching game, `teaching-game.pgn`, was constructed
for this project. Its illustrative play was generated from a legal move
sequence for seed 1711, then annotated and completed by the library's
elementary rook-mate demonstrator. It uses no copied game commentary.
The construction helper is not part of the application image.

## Graphics and native components

This software is based in part on the work of the Independent JPEG Group.
Keep the JDK's `legal/java.desktop/jpeg.md` and the separate OpenJFX
[IJG notice](licenses/openjfx-notices/jpeg_fx.md). The OpenJFX graphics
notices also cover [GCC](licenses/openjfx-notices/gcc.md),
[Mesa](licenses/openjfx-notices/mesa3d.md) and
[PipeWire](licenses/openjfx-notices/pipewire.md).

Thanks to the Eclipse Adoptium and FreeType contributors. The review builds
use Temurin on macOS ARM64, Linux ARM64 and Windows x64. Keep the runtime's
complete `legal` tree, including each module's license and exception texts.
The runtime root is `Contents/runtime/Contents/Home` on macOS,
`lib/runtime` on Linux and `runtime` on Windows. The source archives for a
desktop distribution belong under `sources/jdk` and `sources/openjfx` beside
the application archive. Their BUILD.json files identify the exact inputs.
A local development build may use another JDK and needs its own review.

## Application artwork

The NChess knight (window and launcher icons) is an original geometric
illustration by Konrad Neitzel, [NChess](https://nchess.neitzel.de/),
2026, [CC BY 4.0](licenses/CC-BY-4.0.txt). It contains no font or external
artwork. The drawing program in the source tree is MIT-licensed.

## Runtime notices for review images

Keep the OpenJFX [additional licensing information](licenses/openjfx-notices/ADDITIONAL_LICENSE_INFO)
and [assembly exception](licenses/openjfx-notices/ASSEMBLY_EXCEPTION) from
[OpenJFX 27.0.1.1](https://github.com/openjdk/jfx27u/tree/27.0.1.1-ga)
alongside its license and graphics notices. Exceptions apply only where granted.
For FreeType 2.15.0 bundled by Temurin we use the
[GPLv2 option](https://freetype.org/license.html). Preserve
`legal/java.desktop/freetype.md` including the separate MIT notice for the
hash implementation. Retain the corresponding source. The Classpath
exception applies only to files for which it has been granted.
The project does not redistribute system libraries from Homebrew.
Neither these notices nor a successful local build authorize redistribution
of a complete runtime or of Microsoft redistributables.
