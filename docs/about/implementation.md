# How About NChess works

[About home](README.md) · [Developer reference contents](../README.md#developer-reference) · [Player guide](guide.md) · [Checks and recovery](operations.md)

This reference describes [7259761](https://github.com/kneitzel/NChess/tree/725976148c7b2646aae9b52fc538a1eb50baf4d6).
The application owns the menus, the window and the report. JavaFX supplies
the controls, host browser integration and system clipboard. The chess
library owns the game clock and the opening data.

## Runtime and build boundaries

```mermaid
flowchart TB
    subgraph Local["Desktop application"]
        M["MainView · Datei and Hilfe"] -->|About action| W["AboutWindow"]
        M -->|menu showing| P["NotationPane · pause replay"]
        W --> C["Credits"]
        C --> T["Packaged credits.tsv"]
        C --> V["Build version and opening dictionary"]
        C --> L["Application texts and Java runtime notices"]
    end
    W -->|activate external link| B["System browser"]
    W -->|copy summary| K["System clipboard"]
    subgraph Build["Source and build"]
        S["Source catalogue"] -->|package| T
        S --> G["Credits checker"]
        G -->|generate or compare| E["English acknowledgement tables"]
    end
    E -->|package notices| L
```

The checker runs during maintenance and verification. The desktop reads
packaged inputs and the installed Java runtime. It does not need a source
checkout, a web service or a running external engine to display About.

## Menu and window lifecycle
<!-- doc: id=about.lifecycle kind=implementation audience=developer -->
<!-- relates: ABOUT-01 ABOUT-02 REPLAY-04 -->

[MainView](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/main/java/de/neitzel/nchess/MainView.java#L258-L285) constructs **Datei** and **Hilfe** as
JavaFX menus in `#main-menu`. It requests system placement when `os.name`
starts with `Mac`. The [layout](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/main/java/de/neitzel/nchess/MainView.java#L137-L142) places the menu
bar above the toolbar. [File commands](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/main/java/de/neitzel/nchess/MainView.java#L337-L355) stay in
**Datei**. The browser callback comes from [JavaFX HostServices](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/main/java/de/neitzel/nchess/NChess.java#L72).

```mermaid
stateDiagram-v2
    [*] --> Closed
    Closed --> Loading : Select About
    Loading --> Visible : Catalogue and document index available
    Loading --> Closed : I/O error · show alert
    Visible --> Visible : Select About again · restore and focus
    Visible --> Visible : Choose document · show text or local error
    Visible --> Closed : Close or Escape · clear reference on hiding
```

Each main view holds at most one About window. Its [owned, non-modal stage](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/main/java/de/neitzel/nchess/AboutWindow.java#L53-L81)
retains its selected tab while open. The browser handler runs only on
[activation of an external link](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/main/java/de/neitzel/nchess/AboutWindow.java#L242-L252). A reported
launch failure changes the footer. Handing off a URL does not establish
whether the destination loaded.

**Clock and replay.** The [replay reference](../replay/implementation.md#interruptions)
traces the menu callbacks separately from the About action.
[The desktop timer](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/main/java/de/neitzel/nchess/NChess.java#L89-L91) continues to sample the live game
every 150 ms. [GameViewModel](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/main/java/de/neitzel/nchess/GameViewModel.java#L195-L203) samples the
clock and checks expiration. The timer interval is a display and adjudication
interval, not a time deduction per tick. See the [clock implementation in
NeitzelLib 1.0.12](https://github.com/kneitzel/NeitzelLib/blob/ca50e94db84d0dd8ecd19c4752f8f31ebbcf869f/chess/src/main/java/de/neitzel/chess/game/GameClock.java).

## Catalogue and local documents
<!-- doc: id=about.catalogue kind=implementation audience=developer -->

The [Maven build](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/pom.xml#L85-L103) filters
[the version property](../../src/main/filtered/nchess-build.properties),
packages the [UTF-8 catalogue](../../src/main/resources/de/neitzel/nchess/credits.tsv)
as a resource and includes application notices under `META-INF`.
The catalogue at this revision has 19 data rows. The two project rows
supply the overview. The [credits tab](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/main/java/de/neitzel/nchess/AboutWindow.java#L114-L141)
groups the remaining 17 by their use.

| Input columns | Use |
| --- | --- |
| `id`, `group`, `name`, `version` | Stable lookup key, grouping and display. The long dash suppresses a version label. |
| `url`, `license`, `texts` | External HTTPS destination, label and ordered local paths. A single hyphen denotes an empty list. |
| `artifacts`, `resources` | Maven coordinates and associated source resources for verification. |
| `en`, `de` | English table description and German display description. |

[Loading](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/main/java/de/neitzel/nchess/Credits.java#L43-L88) rejects incomplete rows, invalid project
URLs, duplicate IDs, empty catalogues and unresolved build versions.
The [source checker](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/scripts/check-nchess-rights#L281-L359) performs
additional validation and generates the English tables. Its checks and the
runtime parser serve different purposes.

The [document index](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/main/java/de/neitzel/nchess/Credits.java#L119-L139) keeps the first label per
shared path, adds the English notices and enumerates available files below
the Java runtime's `legal` directory. A [license link](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/main/java/de/neitzel/nchess/AboutWindow.java#L216-L223)
selects the first associated path. The [viewer](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/main/java/de/neitzel/nchess/AboutWindow.java#L148-L182)
loads the selected text and resets the scroll position.

[Document lookup](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/main/java/de/neitzel/nchess/Credits.java#L147-L168) rejects traversal markers,
backslashes and absolute paths. For `legal/`, it resolves the real path
and checks that it stays inside the runtime's legal directory. For other
documents, it reads `META-INF` from the application code location with an
isolated loader. This prevents a library's identically named license from
being shown as the application's own license.

## Support report

[Credits.systemInfo](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/main/java/de/neitzel/nchess/Credits.java#L175-L188) assembles the report when
[the tab is built](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/main/java/de/neitzel/nchess/AboutWindow.java#L191-L207). The displayed summary
and copy action use that same string. An external executable name or analysis
finding appears in a separate local label. [Applying settings](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/main/java/de/neitzel/nchess/MainView.java#L292-L306)
updates the models without rebuilding an existing About window.

| Report field | Source |
| --- | --- |
| NChess and NeitzelLib | Filtered build version and library catalogue entry |
| Java, JavaFX and platform | Runtime version, vendor, JavaFX runtime property with catalogue fallback, OS name, version and architecture |
| **Spielgegner** and **Analyse** | Built-in engine label and an internal or generic external selection indicator |
| **Eröffnungsverzeichnis** | Bundled opening dictionary size and metadata version, or **nicht verfügbar** |

The external selection indicator describes configuration. It does not
confirm that an engine is installed, starts successfully or was queried.
The window writes no profile or game file. Copying hands the summary to
the operating system clipboard.
