# Third-party notices

## Acknowledgements

Thank you to the people who make it possible to play, study and build NChess.

- [NeitzelLib](https://github.com/kneitzel/NeitzelLib) provides the chess rules,
  analysis tools and JavaFX board. The [Lichess opening contributors](https://github.com/lichess-org/chess-openings)
  make opening names, ECO codes and move sequences available under
  [CC0 1.0](https://creativecommons.org/publicdomain/zero/1.0/). The offline
  dictionary includes 3,865 named positions from the [reviewed revision](https://github.com/lichess-org/chess-openings/tree/48a8c0e733facfdc9a3723fe882e51ec28014074).
- The [OpenJDK](https://openjdk.org/) and [OpenJFX](https://openjfx.io/) communities
  provide the runtime and desktop toolkit. We also thank the maintainers of
  [JetBrains Java annotations](https://github.com/JetBrains/java-annotations)
  and [SLF4J](https://www.slf4j.org/).
- The [Apache Maven](https://maven.apache.org/wrapper/) and
  [JUnit](https://github.com/junit-team/junit-framework) teams provide tools
  for building and testing NChess.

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

| Distributed component | Version and origin | License information |
| --- | --- | --- |
| NeitzelLib chess and chessfx | [1.0.12](https://github.com/kneitzel/NeitzelLib/releases/tag/v1.0.12) | [MIT text](licenses/NeitzelLib-MIT.txt) |
| JavaFX base, graphics and controls | 27.0.1.1, platform-specific OpenJFX Maven artifacts | [GNU GPL v2 with the Classpath Exception](licenses/OpenJFX-GPL-2.0-Classpath.txt) |
| JetBrains Java annotations | 26.1.0, transitive NeitzelLib dependency | [Apache License 2.0 text](licenses/JetBrains-Annotations-Apache-2.0.txt) |
| SLF4J API | 2.0.20, transitive NeitzelLib dependency | [MIT text from the JAR](licenses/SLF4J-MIT.txt) |
| Bundled Java runtime | Review builds use [Eclipse Temurin 25.0.5.1+2](https://github.com/adoptium/temurin25-binaries/releases/tag/jdk-25.0.5.1%2B2). See the runtime's `release` file for the version and modules | Notices in the runtime's `legal` directory |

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
the table.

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
