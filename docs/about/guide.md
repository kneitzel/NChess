# Using About NChess

[About home](README.md) · [Player guide contents](../README.md#player-guide) · [Troubleshooting](operations.md#troubleshooting)

## Open and close the window
<!-- doc: id=about.open kind=task audience=player -->
<!-- relates: ABOUT-01 ABOUT-02 REPLAY-04 -->

**A running game clock keeps counting down.** If a menu interrupts playback,
see [Resume after opening a menu](../replay/guide.md#resume-after-opening-a-menu).

1. Make the NChess main window active. On macOS, look at the top of the
   screen. On Windows and Linux, look above the toolbar in the window.
2. Choose **Hilfe → Über NChess**. The first tab shows the version beside
   the author's name. If the window was already open, NChess brings it
   forward. Select the first tab if another tab is still active.
3. Choose a tab for the task below. Use **Schließen** or **Esc** to close
   the window.

| Tab | What you can do |
| --- | --- |
| **Über NChess** | Read the version, visit **Webseite**, **Schachkurs** or **Quellcode auf GitHub**, or open the software and teaching licenses. |
| **Danksagungen** | Find contributors, libraries, data, runtime components, tools and optional services. |
| **Lizenzen** | [Read a local text](#read-a-license-offline) or select another document. |
| **Systeminformationen** | [Prepare a technical summary](#share-system-information) to share with support. |

If you cannot find the menu, [check the version and installation](operations.md#troubleshooting).
The **Datei** menu is in the same bar. For example, choose
**Datei → Lehrpartie öffnen** to open the bundled teaching game.

## Read a license offline
<!-- doc: id=about.licenses kind=task audience=player -->
<!-- relates: ABOUT-03 ABOUT-04 -->

Start in the [About window](#open-and-close-the-window).

1. Open **Danksagungen** and find a contribution. Choose the **license**
   link, for example **CC0 1.0**. Choosing the **project name** opens an
   external site instead.
2. In **Lizenzen**, read the selected text. Use the list above it to
   choose another document. Its accessible name is **Lizenz oder Hinweis
   auswählen**. The list includes individual Java module notices and
   **Alle Hinweise und Quellen (Englisch)**.
3. For the application's own terms, return to **Über NChess** and choose
   the software license under **Eigene Inhalte**.

Some items show a terms label or an external link only. External sites,
including **Nutzungsbedingungen** and **Datenschutz bei Lichess**, may need
a connection.

If a local text is unavailable, try the NChess software license. Record
the missing title, error, NChess version and operating system. Keep private
engine and game information out of screenshots. Save your work and keep
your data files. Never delete them to repair a bundled text. See
[About troubleshooting](operations.md#troubleshooting) for the next step.

In a complete desktop delivery, source archives are separate from the
launcher. See [accompanying sources](../../README.md#sources-accompanying-desktop-packages).

## Share system information
<!-- doc: id=about.share kind=task audience=player -->
<!-- relates: ABOUT-05 -->

Start in the [About window](#open-and-close-the-window).

1. If your analysis engine changed while About was open, close About and
   reopen it. Bringing the old window forward can leave the old choice visible.
2. Choose **Systeminformationen** and review the **Installation** summary.
   It contains software and operating system versions, processor architecture,
   the playing and analysis engines and opening dictionary information.
3. Choose **Systeminformationen kopieren**. Look for **Systeminformationen
   kopiert**. This replaces the contents of your system clipboard.
4. Paste into a private draft, check the text and decide whether to send it.
   A screenshot can expose the local engine name or response after
   **Nur hier sichtbar**. The copy button excludes that label.

For example, if you selected an external analysis engine, the summary
includes these two lines. The first names the built-in opponent.
The second tells support which kind of engine you selected for analysis.

```text
Spielgegner · NeitzelLib Referenzengine
Analyse · Externe UCI-Engine ausgewählt
```

If you see **Kopieren nicht möglich**, the copy failed. The clipboard may
still contain something else. Retry or type the necessary version details
manually. Do not send an unchecked paste.

[Player guide contents](../README.md#player-guide) · [About and platform menus](README.md) · [Report fields and clipboard](implementation.md#support-report) · [Troubleshooting](operations.md#troubleshooting)
