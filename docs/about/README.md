# About NChess and platform menus

[All capabilities](../README.md#by-capability) · [Functional specification contents](../README.md#functional-specification) · [Player guide](guide.md) · [Implementation](implementation.md) · [Operations and checks](operations.md)

**Development version 1.0.1-SNAPSHOT** · Checked 19 December 2026 against
[7259761](https://github.com/kneitzel/NChess/tree/725976148c7b2646aae9b52fc538a1eb50baf4d6).
The [1.0.0 release](https://github.com/kneitzel/NChess/blob/v1.0.0/README.md)
predates this window. This chapter covers About and the placement of
**Datei** and **Hilfe**. It does not specify the individual file commands.

Players can identify their installation, find the people and projects behind
NChess, read local notices and prepare a report for support. Maintainers use
one catalogue for the German application and the English acknowledgements.

## Functional specification

The IDs below identify outcomes independently of the menu layout.
[The About change](https://github.com/kneitzel/NChess/pull/5) introduced the
window and catalogue. [The menu change](https://github.com/kneitzel/NChess/pull/7)
defines the current entry point. Quoted controls use the German interface labels.

| ID | Starting state and action | Expected outcome |
| --- | --- | --- |
| ABOUT-01 | With the main window active, [find Help](guide.md#open-and-close-the-window). | **Datei** and **Hilfe** appear in the system menu on macOS and inside the window on Windows and Linux. **Hilfe → Über NChess** opens About. |
| ABOUT-02 | [Identify the installation](guide.md#open-and-close-the-window). | The window shows the application version, author, website, course and source links. It also offers acknowledgements, licenses and system information. |
| ABOUT-03 | With no connection, [open About and follow a local license](guide.md#read-a-license-offline). | Opening and local navigation require no network request. Activating an external project link asks the system browser to open it. |
| ABOUT-04 | [Find a credit and inspect its license](guide.md#read-a-license-offline). | German descriptions identify contributions. A local license link selects the first associated original. The reader can select other texts, including available Java module notices, in a read-only viewer. |
| ABOUT-05 | [Copy system information](guide.md#share-system-information) with an external analysis engine selected. | The clipboard receives the technical summary and a generic indication of external selection. The separate local label, engine path, options, game and player data stay out of the report. Nothing is submitted to support. |
| ABOUT-06 | A maintainer [adds or updates a component](operations.md#maintain-the-catalogue). | German credits and English tables use the same entries. Checks should flag missing or stale acknowledgements. [Detection is partial](operations.md#limits-of-the-checks). |

## Terms and boundaries

- [Replay and the game clock](../replay/README.md#terms-and-boundaries)
  have separate controls. Check the clock before reading during a game.
- The **playing engine** is the built-in opponent. The **analysis engine**
  may be an external program. The report describes these separately.
- A **credit** describes a contribution. A **local document** contains an
  original text. One credit may reference several documents, several credits
  may share one and a tool may have only a terms label or an external link.
- The **support report** is the block of text offered for copying. It excludes
  the separate label beginning **Nur hier sichtbar**.

## Observed behavior awaiting a decision

These observations describe this build. They remain open as product rules.

| Question | Current behavior | Practical consequence |
| --- | --- | --- |
| D2 · Should About stop a live clock? | The active clock continued during a timed local game. | Read after the game if time matters. |
| A1 · Should an open report refresh? | Showing an existing window again kept its opening-time engine selection. | Close and reopen About after changing the engine. |
| A2 · When should replay pause? | [Menu interruption during replay](../replay/README.md#menu-interruption) | [Resume after opening a menu](../replay/guide.md#resume-after-opening-a-menu). |

## Worked examples

**A license without a connection.** Start with a working installation and no
network. In **Danksagungen**, activate **CC0 1.0**. **Lizenzen** becomes
active and displays the text from the installation. Choosing a project name
instead requests the browser. The browser may need a connection.

**A missing runtime document.** Select an entry whose runtime file is absent.
The viewer reports that the text is unavailable. Selecting the NChess software
license should still work if the application archive is intact. Follow the
[recovery procedure](operations.md#recover-from-a-missing-text) before treating
the installation as complete.

**A changed engine.** Open About with internal analysis selected, change
the selection and invoke About again. The same window may still report
internal analysis. Close it and open a fresh window to obtain the new selection.
This illustrates A1. The [copy boundary](implementation.md#support-report)
applies to both reports.

## Implementation and evidence

[Follow the components and data](implementation.md) or
[trace each outcome to code, checks and limitations](operations.md#verification-by-rule).
The desktop has no dedicated About account, service, background synchronization
or separate user data store.
