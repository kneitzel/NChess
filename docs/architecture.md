# Application architecture

[Architecture decisions](SPECIFICATION.md#architecture-decisions) · [Product handbook](README.md) · [Dependency versions](../pom.xml) · [Notices](../THIRD-PARTY-NOTICES.md)

NChess owns the user's sessions, commands, preferences, files and desktop
packaging. It consumes [NeitzelLib 1.0.12](https://github.com/kneitzel/NeitzelLib/tree/v1.0.12).
Use the dependency version in the POM when reproducing a behavior.

- [Board input](USER_GUIDE.md#moving-a-piece) passes a request to the application. The
  chessfx control displays a snapshot. [Game play](DEVELOPMENT.md#playing-a-local-game-in-nchess) owns
  acceptance, clocks and the lifetime of a computer reply. The chess library
  supplies legal moves and search.
- [Study editing](DEVELOPMENT.md#editing-a-game-as-a-variation-tree) keeps variations apart from live play.
  [Analysis](DEVELOPMENT.md#analyzing-a-position-or-a-complete-game-in-nchess) associates results with the selected
  position. [File exchange](DEVELOPMENT.md#exchanging-games-and-edited-positions) distinguishes a complete
  document from portable moves or a single position.
- [Desktop wiring](DEVELOPMENT.md#connecting-the-nchess-desktop-workspace-to-the-library) binds the view model to the board.
  [Image checks](DEVELOPMENT.md#building-and-checking-the-offline-application-image) exercise the launcher on each host.
  Use [settings](DEVELOPMENT.md#configuring-local-data-and-external-engines) to choose optional local resources.

## Source and license

The detailed application guides adapt the [NeitzelLib handbook](https://github.com/kneitzel/NeitzelLib/tree/c1961aeed6c28fe3c6290dde84046a9e12221ec8/chess/docs).
Copyright (c) 2025–2026 Konrad Neitzel. The [MIT license terms](../LICENSE.md)
apply to these technical notes. For course materials and third-party resources
see the separate [credits](../THIRD-PARTY-NOTICES.md).
