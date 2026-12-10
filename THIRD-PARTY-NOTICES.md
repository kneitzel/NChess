# Third-party notices

| Distributed component | Version and origin | License information |
| --- | --- | --- |
| NeitzelLib chess and chessfx | 1.0.11, [released Maven artifacts](https://github.com/kneitzel/NeitzelLib/releases/tag/v1.0.11) | [MIT text](licenses/NeitzelLib-MIT.txt) |
| JavaFX base, graphics and controls | 27.0.1.1, platform-specific OpenJFX Maven artifacts | [GNU GPL v2 with the Classpath Exception](licenses/OpenJFX-GPL-2.0-Classpath.txt) |
| JetBrains Java annotations | 26.1.0, transitive NeitzelLib dependency | [Apache License 2.0 text](licenses/JetBrains-Annotations-Apache-2.0.txt) |
| SLF4J API | 2.0.20, transitive NeitzelLib dependency | [MIT text from the JAR](licenses/SLF4J-MIT.txt) |
| Bundled Java runtime | The JDK 25 update and vendor reported by the runtime's `release` file | Notices in the runtime's `legal` directory |

Upstream sources and release history are available from the
[OpenJFX 27 update project](https://github.com/openjdk/jfx27u),
[OpenJDK 25 update project](https://github.com/openjdk/jdk25u),
[JetBrains annotations project](https://github.com/JetBrains/java-annotations),
and [SLF4J archives](https://www.slf4j.org/download.html).
Retain these notices and the vendor-specific corresponding source for the
versions and binaries used when distributing the combined application image.

The small built-in opening set (`teaching-openings.pgn`) contains original
illustrative PGN, with synthetic outcomes used to demonstrate book counts.
It follows the NeitzelLib MIT license. The small set of factual ECO labels
uses the [CC0 Lichess opening reference](https://github.com/lichess-org/chess-openings).
The chess-piece outlines are original JavaFX shape coordinates in
`chessfx` and follow the NeitzelLib MIT license. Coordinate labels use
the platform font and ASCII characters.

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
The [OpenJFX graphics notices](licenses/openjfx-notices/) accompany the
platform graphics component.
