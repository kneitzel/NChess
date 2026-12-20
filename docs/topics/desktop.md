# Check the desktop installation

[Product handbook](../README.md) · [Exchange an original lesson](lesson-packages.md)

## Task
<!-- doc: id=desktop.use kind=task audience=player -->
<!-- relates: APP-01 APP-02 -->

Keep the application bundle together. Start it with an isolated test profile for installation checks. Open a shared game and verify that the board, notation and application menus appear. Use **Über NChess** to inspect the running version and packaged notices. Review the report before sharing it.

## Functional specification

| ID | Starting point and action | Expected result |
| --- | --- | --- |
| APP-01 | Launch the macOS image in the offline relocation check | The native window presents the title and all 64 board squares. |
| APP-02 | Start the same candidate on other platforms | The packaged runtime and required resources work on the target operating system. |

## Implementation
<!-- doc: id=desktop.design kind=implementation audience=developer -->
<!-- relates: APP-01 APP-02 -->

The launcher starts JavaFX and loads the packaged modules. The POM selects NeitzelLib 1.0.12. A sibling library checkout can have a newer version. DesktopChecks drives the real scene and validates the loaded content.

[NChess.java](../../src/main/java/de/neitzel/nchess/NChess.java) · [pom.xml](../../pom.xml)

## Operations
<!-- doc: id=desktop.run kind=troubleshooting audience=operator -->
<!-- relates: APP-01 APP-02 -->

Follow the [platform-specific build and smoke instructions](../../README.md#build-and-launch). Preserve the launch log, platform and image identity. A JVM run cannot attest to packaged resources. On macOS use a fresh output directory for each relocation check.

## Verification by rule

| Rule | Code | Evidence and limits |
| --- | --- | --- |
| APP-01 | [NChess.java](../../src/main/java/de/neitzel/nchess/NChess.java) | [DesktopChecks.java](../../src/main/java/de/neitzel/nchess/DesktopChecks.java#L54) · The local image passed the macOS relocation and smoke check. |
| APP-02 | [pom.xml](../../pom.xml) | [DesktopChecks.java](../../src/main/java/de/neitzel/nchess/DesktopChecks.java#L54) · [Windows image run](https://github.com/kneitzel/nchess-windows-ci/actions/runs/50617385800) · [packaged launch](../../src/main/java/de/neitzel/nchess/DesktopChecks.java) (f98074d, Linux and macOS ARM64, Windows Server 2025 x64, bundled Java 25.0.5.1) · The matching launchers passed offline game, board, study and resource checks on all three platforms. |

[Product handbook](../README.md)
