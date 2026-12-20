# Operating and checking About NChess

[About home](README.md) · [Operations manual contents](../README.md#operations-manual) · [Verification contents](../README.md#verification) · [Developer reference contents](../README.md#developer-reference) · [Source and distribution review](../../RIGHTS.md)

## Check an installation

Use the main window of **1.0.1-SNAPSHOT** at the [documented revision](https://github.com/kneitzel/NChess/tree/725976148c7b2646aae9b52fc538a1eb50baf4d6).
No account, engine, administrator rights or network connection is required to
read the local documents. Use an ordinary desktop session. A build from source
may need repository access to fetch dependencies.

1. With no timed game in progress, open **Hilfe → Über NChess**. Check the
   version and all four tabs. Confirm the menu placement with the
   [platform guide](guide.md#open-and-close-the-window).
2. In **Danksagungen**, follow **CC0 1.0**, then switch to the software
   license and a Java module notice under **Lizenzen**. Each selection
   should show readable text without starting a browser.
3. Compare **Systeminformationen** with the installation. For a clipboard
   check, use a test desktop with synthetic settings and a disposable
   clipboard. Paste locally and compare with the displayed summary. Confirm
   that the separate local engine label is absent.
4. Close About. Reopen it after changing settings to refresh the report.

To check the effect of opening the window during a timed game, follow
[Check replay and About](../replay/operations.md#check-replay-and-about).

## Troubleshooting
<!-- doc: id=about.troubleshooting kind=troubleshooting audience=player,operator -->

| Symptom | Action |
| --- | --- |
| Missing **Hilfe** or **Datei** | Activate the main window and check the macOS screen menu or the Windows/Linux window menu. Confirm the running package. Version 1.0.0 predates About. |
| **Die Projektinformationen konnten nicht geladen werden.** | Record the error and the version of the installed package. Ask the person maintaining the installation to check the package. |
| **Der ausgewählte Text ist in dieser Installation nicht verfügbar.** | Follow the [local license checks](guide.md#read-a-license-offline). For repairs, ask the maintainer to follow “Recover from a missing text” in the Operations manual. |
| **Der Browser konnte nicht geöffnet werden.** | Check the default browser and desktop policy. Local texts remain accessible. A remote page failure after browser launch may appear only in the browser. |
| **Kopieren nicht möglich** | Check access to the desktop clipboard. Retry with a private draft. Never assume a previous clipboard value is the current report. |
| Unexpected engine information | Close and reopen About. Check the selected analysis engine separately from the built-in opponent. Selection alone does not establish that the engine works. |
| **Eröffnungsverzeichnis · nicht verfügbar** | This message concerns the opening dictionary. Record the version and ask the maintainer to check the installation. Changing the engine will not restore the dictionary. |

### Diagnose the installed package
<!-- doc: id=about.diagnose kind=procedure audience=operator -->

If About failed to open with an I/O error, check the build version resource,
catalogue and readable runtime notices. Restore a complete matching
installation if necessary. For an unavailable opening dictionary, inspect
the bundled resource and [its build instructions](../../README.md#reproducing-the-dictionary).
For a missing document, [isolate the affected text](#recover-from-a-missing-text).

### Recover from a missing text
<!-- doc: id=about.recovery kind=procedure audience=operator -->

1. Review the [player's local license checks](guide.md#read-a-license-offline)
   and identify the affected package.
2. Determine the source using the [document lookup rules](implementation.md#catalogue-and-local-documents).
   Check runtime notices in the **running** Java installation. A desktop
   image has its own runtime. Other originals come from the application JAR.
3. For a development image, rebuild using the designated Temurin JDK.
   A Homebrew JDK used in testing lacked `legal/java.desktop/freetype.md`.
   For an installed image, restore the complete matching package from a
   trusted source. Keep the corresponding notices and source archives with it.
   Do not substitute files from a different version.
4. Repeat the failed selection and the local software-license check.
   Escalate a remaining mismatch with the recorded version and document name.
   A readable substitute cannot verify the missing original.

About has no independent service, backup, migration or uninstall step.
Before replacing an application, save open work and preserve the configured
[application data directory](../../README.md). Never clear a player's data
to repair a bundled text. Rollback restores the prior feature set. Version
1.0.0 cannot be used to verify this window. Full reinstall and rollback
were not exercised in this documentation check.

## Maintain the catalogue

Follow [Maintaining credits](../../RIGHTS.md#maintaining-credits) for the
source of truth, regeneration command and manual review. Work in a trusted
NChess checkout. Inspect the diff of the catalogue and generated English
tables together. Preserve handwritten notices. Website acknowledgements need
separate review.

From the project root, run the read-only catalogue checks with Python 3.

```sh
python3 -I scripts/check-nchess-rights credits
python3 -I scripts/test-credits.py
```

For Java and image checks use the [project build and platform instructions](../../README.md#build-and-launch).
The development baseline uses JDK 25, JavaFX 27.0.1.1 and NeitzelLib
1.0.12. Desktop acceptance uses Temurin 25.0.5.1+2. The commands below
show the macOS path with dependencies available and a graphical session.

```sh
./mvnw test
./mvnw clean verify javadoc:test-javadoc
./target/app/NChess.app/Contents/MacOS/NChess --smoke-test
```

Expect a zero exit and **NChess offline check passed** from the launcher.
For delivery, check a relocated image and its matching sources separately.
The development checks do not authorize a release.

## Verification by rule

The 19 December baseline is supplemented by local checks on 20 December 2026. The [functional rules](README.md#functional-specification)
give the expected outcomes. Follow the links for individual assertions.

| Rule and task | Code | Check and observed result | Remaining limit |
| --- | --- | --- | --- |
| [ABOUT-01 · Find Help](guide.md#open-and-close-the-window) | [Placement](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/main/java/de/neitzel/nchess/MainView.java#L277-L284) | [Startup assertion](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/main/java/de/neitzel/nchess/DesktopChecks.java#L97-L106) passed on macOS and Windows. [menu](../../scripts/desktop/DesktopProbe.java) (f98074d, Linux ARM64, Temurin 25.0.5.1+2, JavaFX 27.0.1.1, Xvfb, isolated network) · The window menu contained Datei and Hilfe. Native pointer clicks on Hilfe and Über NChess opened the owned About window. | Native macOS system-menu and Windows window-menu selection still need desktop observations. |
| [ABOUT-02 · Identify the installation](guide.md#open-and-close-the-window) | [Window](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/main/java/de/neitzel/nchess/AboutWindow.java#L53-L81) and [overview](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/main/java/de/neitzel/nchess/AboutWindow.java#L87-L107) | [Startup check](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/main/java/de/neitzel/nchess/DesktopChecks.java#L106-L130) found four tabs and the version. A separate probe confirmed the owner and window reuse. [overview](../../scripts/desktop/DesktopProbe.java) (f98074d, Linux ARM64, Temurin 25.0.5.1+2, JavaFX 27.0.1.1, Xvfb, isolated network) · The visible author and all three captions matched. Each link dispatched exactly its independently specified URL to a recorder. | The remote sites were not contacted. |
| [ABOUT-03 · Work offline](guide.md#read-a-license-offline) | [Local navigation](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/main/java/de/neitzel/nchess/AboutWindow.java#L216-L223) and [external action](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/main/java/de/neitzel/nchess/AboutWindow.java#L242-L252) | [Input checks](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/test/java/de/neitzel/nchess/CreditsTest.java#L54-L62) passed. The browser callback stayed idle on opening and local navigation. A simulated launch failure produced the expected message. [offline](../../scripts/desktop/DesktopProbe.java) (f98074d, Linux ARM64, Temurin 25.0.5.1+2, JavaFX 27.0.1.1, Xvfb, isolated network) · The trace detected a blocked control and no other IP destination through shutdown. Both local keys and texts matched and no browser callback fired. [dispatch](../../scripts/desktop/DesktopProbe.java) (f98074d, Linux ARM64, Temurin 25.0.5.1+2, JavaFX 27.0.1.1, Xvfb, isolated network) · Two explicit Webseite activations produced one matching request each. Local navigation and closure produced none. | The isolated Linux run observes connect and addressed send calls with strace. It does not qualify other platforms. |
| [ABOUT-04 · Read originals](guide.md#read-a-license-offline) | [Text lookup](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/main/java/de/neitzel/nchess/Credits.java#L147-L168) | [Document test](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/test/java/de/neitzel/nchess/CreditsTest.java#L19-L34) and [image checks](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/main/java/de/neitzel/nchess/DesktopChecks.java#L112-L138) passed. The missing-text probe recovered by selecting the application license. [german](../../scripts/desktop/DesktopProbe.java) (f98074d, Linux ARM64, Temurin 25.0.5.1+2, JavaFX 27.0.1.1, Xvfb, isolated network) · Each German credit matched its group and adjacent contribution. Swapping descriptions and moving OpenJFX triggered the expected ID diagnostics. [firstOriginal](../../scripts/desktop/DesktopProbe.java) (f98074d, Linux ARM64, Temurin 25.0.5.1+2, JavaFX 27.0.1.1, Xvfb, isolated network) · With the second OpenJFX text preselected, its credit opened the first key and the full read-only text matched the packaged original. [notice](../../scripts/desktop/NoticeProbe.java) (f98074d, macOS 27.2.1 ARM64, NChess.app 1.0.1-SNAPSHOT, bundled Java 25.0.5.1) · In the installed selector, legal/java.base/aes.md replaced the previous text and matched the full read-only runtime file. | Other runtime builds require their own comparison. |
| [ABOUT-05 · Share a report](guide.md#share-system-information) | [Composition](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/main/java/de/neitzel/nchess/Credits.java#L175-L188) and [copy handler](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/main/java/de/neitzel/nchess/AboutWindow.java#L191-L207) | [Report checks](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/test/java/de/neitzel/nchess/CreditsTest.java#L40-L51) passed. A separate probe confirmed refresh on reopening and exclusion of a synthetic filename from the summary. [privacy](../../scripts/desktop/DesktopProbe.java) (f98074d, Linux ARM64, Temurin 25.0.5.1+2, JavaFX 27.0.1.1, Xvfb, isolated network) · Both fresh dialogs showed the correct private hint and a generic external selection. No engine, option, player, event or study ID marker reached the report. [clipboard](../../scripts/desktop/DesktopProbe.java) (f98074d, Linux ARM64, Temurin 25.0.5.1+2, JavaFX 27.0.1.1, Xvfb, isolated network) · Copy replaced a sentinel with the exact displayed report including line breaks, excluded the local label and button and displayed success. [localCopy](../../scripts/desktop/DesktopProbe.java) (f98074d, Linux ARM64, Temurin 25.0.5.1+2, JavaFX 27.0.1.1, Xvfb, isolated network) · A fresh exact copy succeeded. The monitored process made only the blocked control connection and no browser request through shutdown. | Clipboard evidence is confined to a disposable X server. |
| [ABOUT-06 · Maintain credits](#maintain-the-catalogue) | [Checker](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/scripts/check-nchess-rights#L281-L374) | The check and [four regression tests](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/scripts/test-credits.py#L24-L56) passed. [bilingual](../../scripts/desktop/DesktopProbe.java) (f98074d, Linux ARM64, Temurin 25.0.5.1+2, JavaFX 27.0.1.1, Xvfb, isolated network) · All English rows and German group, URL and contribution mappings matched. The two Project entries use overview links and license captions. Omission, swap and stale-text controls identified language and credit. [drift](../../scripts/test-credit-drift.py) (f98074d, macOS 27.2.1 ARM64, Python 3, packaged NChess.app) · The clean image matched the catalogue. Three fresh copies detected an extra filtered file, a stale wrapper credit and an absent runtime file after notice regeneration. | Run the independent suite alongside the source checker. |

The JVM suite had 57 passing tests on macOS ARM64 and Windows x64. The
macOS rerun verified the packaged application's class files against a
clean compilation. The Windows source tree matched the application sources.
The menu smoke check fires the About item directly. The separate macOS
probes exercised menu showing, dismissal, clock sampling, settings changes
and local failure handling. They are exploratory checks outside the committed
suite. The settings probe changed the model directly. It did not configure or
launch a real engine.

## Limits of the checks

The original source checker alone accepted three synthetic changes. On macOS,
run `python3 -I scripts/test-credit-drift.py` after packaging. The independent
suite verifies the actual installed catalogue and checks disposable changes to
the filtered inventory, wrapper version and runtime paths. Review new files
and changed permissions separately.

- Inspect additional files under [the filtered resource root](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/pom.xml#L85-L93).
  The source inventory enumerates regular resources and licenses.
- Compare [the Maven Wrapper version](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/.mvn/wrapper/maven-wrapper.properties#L1)
  to the [catalogue](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/main/resources/de/neitzel/nchess/credits.tsv#L16).
  The Maven dependency check does not compare the wrapper property.
- Check every listed runtime path in the target image. A missing runtime
  reference can survive source validation after regenerating the notices.
  The [desktop check](https://github.com/kneitzel/NChess/blob/725976148c7b2646aae9b52fc538a1eb50baf4d6/src/main/java/de/neitzel/nchess/DesktopChecks.java#L131-L135) reads each listed text.

These cases describe detection limits. No missing third-party attribution
was established by these probes.
