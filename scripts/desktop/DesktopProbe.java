package de.neitzel.nchess;

import de.neitzel.chess.Position;
import de.neitzel.chess.study.GameDocuments;
import de.neitzel.chess.study.GameDocument;
import de.neitzel.chess.study.Pgn;
import de.neitzel.chess.study.NodeAnnotations;
import de.neitzel.chess.study.VariationTree;
import de.neitzel.chess.Side;
import de.neitzel.chess.game.GameClock;
import de.neitzel.chess.notation.Fen;
import de.neitzel.chess.notation.UciMove;
import de.neitzel.chessfx.ChessBoard;
import java.nio.file.Path;
import java.nio.file.Files;
import java.util.Map;
import java.util.Optional;
import javafx.scene.control.Button;
import javafx.scene.layout.VBox;
import javafx.scene.layout.FlowPane;
import javafx.scene.control.ScrollPane;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.control.Labeled;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.TabPane;
import javafx.scene.control.TextArea;
import javafx.scene.layout.BorderPane;
import javafx.scene.control.MenuBar;
import javafx.scene.image.Image;
import javafx.scene.input.MouseButton;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.robot.Robot;
import javafx.stage.Stage;
import javafx.stage.Window;

/** Display checks run in a separate process with a private home and X server. */
final class DesktopProbe {
    /** Disposable game and background workers. */
    final GameViewModel model = new GameViewModel();
    /** Browser requests are recorded locally. */
    final List<String> requests = new ArrayList<>();
    /** Real desktop with persistence disabled. */
    final MainView view = new MainView(model, Path.of(System.getProperty("nchess.dataDir")), false, requests::add);
    /** Test owner with the application icon. */
    final Stage stage = new Stage();

    /** Opens the desktop at the launcher size. */
    DesktopProbe() {
        stage.getIcons().add(new Image(NChess.class.getResource("NChess.png").toExternalForm()));
        stage.setScene(new Scene(view, 1050, 710));
        stage.show();
        stage.requestFocus();
    }

    /**
     * Runs one scenario and propagates errors to the command.
     * @param args check name
     * @throws Exception on timeout or check failure
     */
    public static void main(String[] args) throws Exception {
        var task = new FutureTask<Void>(() -> {
            var probe = new DesktopProbe();
            try {
                waitFx(350);
                switch (args[0]) {
                    case "menu" -> probe.menu();
                    case "decisions" -> probe.decisions();
                    case "overview" -> probe.overview();
                    case "offline" -> probe.offline();
                    case "dispatch" -> probe.dispatch();
                    case "german" -> probe.german();
                    case "firstOriginal" -> probe.firstOriginal();
                    case "privacy" -> probe.privacy();
                    case "clipboard" -> probe.clipboard();
                    case "localCopy" -> probe.localCopy();
                    case "bilingual" -> probe.bilingual();
                    case "startPosition" -> probe.startPosition();
                    case "arrows" -> probe.arrows();
                    case "reply" -> probe.reply();
                    case "empty" -> probe.empty();
                    case "intervals" -> probe.intervals();
                    case "reschedule" -> probe.reschedule();
                    case "drawing" -> probe.drawing();
                    case "leaveNotation" -> probe.leaveNotation();
                    case "invalidJump" -> probe.invalidJump();
                    case "automatic" -> probe.automatic();
                    case "manual" -> probe.manual();
                    case "clocks" -> probe.clocks();
                    case "layers" -> probe.layers();
                    case "fen" -> probe.fen();
                    case "lateImport" -> probe.lateImport();
                    case "identities" -> probe.identities();
                    case "staleHit" -> probe.staleHit();
                    case "opening" -> probe.opening();
                    case "saving" -> probe.saving();
                    default -> throw new IllegalArgumentException(args[0]);
                }
                System.out.println("PASS " + args[0]);
            } finally {
                probe.view.close();
                probe.model.stopWorker();
                probe.stage.close();
            }
            return null;
        });
        Platform.startup(() -> Platform.runLater(task));
        try {
            task.get(40, TimeUnit.SECONDS);
        } finally {
            Platform.exit();
        }
    }

    /**
     * Pumps events while waiting for native input or delayed actions.
     * @param millis duration in milliseconds
     */
    static void waitFx(int millis) {
        var loop = new Object();
        var timer = new javafx.animation.PauseTransition(javafx.util.Duration.millis(millis));
        timer.setOnFinished(event -> Platform.exitNestedEventLoop(loop, true));
        timer.play();
        Platform.enterNestedEventLoop(loop);
    }

    /**
     * Checks an observable effect.
     * @param ok required condition
     * @param message diagnostic on failure
     */
    static void check(boolean ok, String message) {
        if (!ok) {
            throw new AssertionError(message);
        }
    }

    /** Exercises the information window and menu transitions without touching the clipboard. */
    // verifies: REPLAY-04/M
    // verifies: ABOUT-05/R
    // verifies: TIME-03/A
    private void decisions() {
        var menus = ((MenuBar) view.lookup("#main-menu")).getMenus();
        var file = menus.getFirst();
        var help = menus.getLast();
        var positions = active();
        file.show();
        waitFx(700);
        stopped(1, positions.get(1));
        file.hide();
        help.show();
        waitFx(700);
        stopped(1, positions.get(1));
        help.hide();
        await(() -> "Pause".equals(button("play").getText()), 800);
        at(1, positions.get(1));
        await(() -> model.displayedPly() == 2, 1500);
        button("play").fire();
        file.show();
        file.hide();
        waitFx(650);
        stopped(2, positions.get(2));
        button("play").fire();
        help.show();
        button("back").fire();
        help.hide();
        waitFx(650);
        stopped(1, positions.get(1));
        button("play").fire();
        file.show();
        four();
        file.hide();
        waitFx(650);
        stopped(-1, positions.getLast());

        var clock = new GameClock.Settings(java.time.Duration.ofMinutes(5), java.time.Duration.ZERO);
        line(new GameSetup(Position.initial(), Optional.empty(), GameSetup.Level.BEGINNER, clock),
                "e2e4", "e7e5", "g1f3", "b8c6");
        var before = model.clockProperty().get();
        button("play").fire();
        help.show();
        var open = help.getItems().getFirst();
        open.fire();
        help.hide();
        waitFx(700);
        stopped(0, positions.getFirst());
        var window = Window.getWindows().stream().filter(AboutWindow.class::isInstance)
                .map(AboutWindow.class::cast).findFirst().orElseThrow();
        var scene = window.getScene();
        var warning = scene.lookup("#clock-warning");
        model.sampleClocks();
        check(warning.isVisible() && model.clockProperty().get().running()
                && model.clockProperty().get().white().compareTo(before.white()) < 0, "Clock stopped");
        ((TabPane) scene.lookup(".tab-pane")).getSelectionModel().select(3);
        waitFx(150);
        var report = (Label) scene.lookup("#system-info");
        var initial = report.getText();
        model.configure(external(Path.of("SecretMarker")));
        check(report.getText().equals(initial), "Report changed before refresh");
        open.fire();
        check(window.isShowing() && report.getText().contains("Externe UCI-Engine ausgewählt")
                && !report.getText().contains("SecretMarker"), "Stale or private report");
        model.configure(AppSettings.DEFAULT);
        ((Button) scene.lookup("#refresh-system")).fire();
        check(report.getText().equals(initial), "Explicit refresh failed");
        model.togglePause();
        var paused = model.clockProperty().get();
        check(!warning.isVisible() && !paused.running(), "Paused warning");
        window.close();
        open.fire();
        waitFx(120);
        model.sampleClocks();
        check(paused.equals(model.clockProperty().get()), "About restarted the clock");
        Window.getWindows().stream().filter(AboutWindow.class::isInstance)
                .map(AboutWindow.class::cast).findFirst().orElseThrow().close();
    }

    /**
     * Selects the native system menu or the window menu and checks the owner.
     * @throws Exception if system accessibility or the menu is unavailable
     */
    // verifies: ABOUT-01/M
    private void menu() throws Exception {
        var bar = (MenuBar) view.lookup("#main-menu");
        check(stage.isFocused(), "Expected focused NChess window");
        if (System.getProperty("os.name").startsWith("Mac")) {
            check(bar.isUseSystemMenuBar(), "Expected native menu");
            var process = new ProcessBuilder("osascript", "-e", """
                    tell application "System Events"
                        set target to first application process whose unix id is %d
                        tell target
                            if not frontmost then error "NChess is not active"
                            tell menu bar 1
                                if not (exists menu bar item "Datei") then error "Missing Datei"
                                click menu bar item "Hilfe"
                                click menu item "Über NChess" of menu 1 of menu bar item "Hilfe"
                            end tell
                        end tell
                    end tell
                    """.formatted(ProcessHandle.current().pid())).inheritIO().start();
            try {
                await(() -> !process.isAlive(), 10000);
                check(process.exitValue() == 0, "Native selection failed");
            } finally {
                if (process.isAlive()) {
                    process.destroyForcibly();
                }
            }
        } else {
            check(!bar.isUseSystemMenuBar(), "Expected focused window menu");
            windowMenu(bar);
        }
        await(() -> Window.getWindows().stream().anyMatch(w -> w instanceof AboutWindow a && a.isShowing()
                && a.getOwner() == stage && "Über NChess".equals(a.getTitle())), 3000);
    }

    /**
     * Selects the window menu via native pointer events.
     * @param bar visible window menu
     */
    private void windowMenu(MenuBar bar) {
        var robot = new Robot();
        for (String caption : List.of("Datei", "Hilfe", "Über NChess")) {
            var owner = caption.startsWith("Über") ? Window.getWindows().stream()
                    .filter(javafx.stage.PopupWindow.class::isInstance).findFirst().orElseThrow() : stage;
            var label = owner.getScene().getRoot().lookupAll(".label").stream()
                    .filter(node -> node instanceof Labeled text && caption.equals(text.getText()))
                    .filter(node -> node.isVisible() && node.localToScreen(node.getBoundsInLocal()) != null)
                    .findFirst().orElseThrow(() -> new AssertionError(caption));
            var bounds = label.localToScreen(label.getBoundsInLocal());
            if (owner == stage) {
                check(bar.localToScreen(bar.getBoundsInLocal()).contains(bounds.getCenterX(), bounds.getCenterY()),
                        caption + " outside menu");
            }
            System.out.println(caption + " " + bounds.getCenterX() + ", " + bounds.getCenterY());
            if (!caption.equals("Datei")) {
                robot.mouseMove(bounds.getCenterX(), bounds.getCenterY());
                waitFx(100);
                robot.mouseClick(MouseButton.PRIMARY);
                waitFx(300);
            }
        }
    }

    /**
     * Shows the information window without invoking an external browser.
     * @return the active tab pane
     * @throws Exception if the catalogue cannot be read
     */
    private TabPane about() throws Exception {
        var window = new AboutWindow(stage, () -> AppSettings.DEFAULT, () -> null, requests::add);
        window.show();
        waitFx(120);
        return (TabPane) ((BorderPane) window.getScene().getRoot()).getCenter();
    }

    /**
     * Finds exactly one active link within one tab.
     * @param tabs dialog
     * @param caption expected caption
     * @return matching link
     */
    private static Hyperlink link(TabPane tabs, String caption) {
        var matches = tabs.getSelectionModel().getSelectedItem().getContent().lookupAll(".hyperlink").stream()
                .map(Hyperlink.class::cast).filter(h -> h.isVisible() && caption.equals(h.getText())).toList();
        check(matches.size() == 1, caption + " count " + matches.size());
        return matches.getFirst();
    }

    /**
     * Compares captions to independently reviewed destinations.
     * @throws Exception if opening fails
     */
    // verifies: ABOUT-02/L
    private void overview() throws Exception {
        var tabs = about();
        var content = tabs.getTabs().getFirst().getContent();
        check(tabs.getSelectionModel().getSelectedIndex() == 0 && content.lookupAll(".label").stream()
                .anyMatch(n -> n instanceof Label l && l.isVisible() && l.getText().startsWith("von Konrad Neitzel  ·  Version ")),
                "Missing author");
        var expected = java.util.Map.of("Webseite", "https://nchess.neitzel.de/",
                "Schachkurs", "https://nchess.neitzel.de/#schachkurs",
                "Quellcode auf GitHub", "https://github.com/kneitzel/NChess");
        check(requests.isEmpty(), "Unexpected dispatch");
        expected.forEach((caption, url) -> {
            link(tabs, caption).fire();
            check(requests.equals(List.of(url)), caption + " dispatched " + requests);
            requests.clear();
        });
    }

    /**
     * Tests both observers before opening the dialog in a disconnected namespace.
     * @throws Exception for an unexpected connection result
     */
    private void controls() throws Exception {
        try (var socket = new java.net.Socket()) {
            socket.connect(new java.net.InetSocketAddress("192.0.2.1", 443), 500);
            throw new AssertionError("Expected blocked network");
        } catch (java.net.SocketException expected) {
            System.out.println("Control blocked");
        }
        java.util.function.Consumer<String> recorder = requests::add;
        recorder.accept("control");
        check(requests.equals(List.of("control")), "Browser recorder");
        requests.clear();
    }

    /**
     * Follows a local license and switches to another original.
     * @param tabs active dialog
     */
    private void localLicense(TabPane tabs) {
        tabs.getSelectionModel().select(1);
        link(tabs, "CC0 1.0").fire();
        var content = tabs.getTabs().get(2).getContent();
        var selector = (javafx.scene.control.ComboBox<?>) content.lookup("#license-selector");
        var viewer = (TextArea) content.lookup("#license-text");
        check(tabs.getSelectionModel().getSelectedIndex() == 2
                && "licenses/CC0-1.0.txt".equals(selector.getValue())
                && viewer.getText().contains("CC0 1.0"), "Opening license");
        selector.getSelectionModel().select(selector.getItems().indexOf("LICENSE.md"));
        check("LICENSE.md".equals(selector.getValue()) && viewer.getText().contains("MIT License"), "Software license");
    }

    /**
     * Checks local operations through deferred work and closure.
     * @throws Exception if a control or the catalogue fails
     */
    // verifies: ABOUT-03/L
    private void offline() throws Exception {
        controls();
        var tabs = about();
        localLicense(tabs);
        tabs.getSelectionModel().select(3);
        waitFx(350);
        ((Stage) tabs.getScene().getWindow()).close();
        waitFx(350);
        check(requests.isEmpty(), "Unexpected browser request");
    }

    /**
     * Checks dispatch counts before and after each explicit activation.
     * @throws Exception if the catalogue cannot be opened
     */
    // verifies: ABOUT-03/E
    private void dispatch() throws Exception {
        var tabs = about();
        check(requests.isEmpty(), "Eager dispatch");
        localLicense(tabs);
        tabs.getSelectionModel().select(0);
        check(requests.isEmpty(), "Local navigation dispatched a request");
        var website = link(tabs, "Webseite");
        String url = "https://nchess.neitzel.de/";
        website.fire();
        check(requests.equals(List.of(url)), "First activation");
        website.fire();
        check(requests.equals(List.of(url, url)), "Repeated activation");
        ((Stage) tabs.getScene().getWindow()).close();
        waitFx(250);
        check(requests.equals(List.of(url, url)), "Dispatch on close");
    }

    /**
     * Reads the source independently of the application's catalogue parser.
     * @return source fields in catalogue order
     * @throws Exception for unreadable source
     */
    private static List<String[]> rows() throws Exception {
        return Files.readAllLines(Path.of("src/main/resources/de/neitzel/nchess/credits.tsv")).stream()
                .skip(1).map(s -> s.split("\t", -1)).toList();
    }

    /**
     * Locates the group and adjacent description of each rendered contribution.
     * @param tabs dialog under test
     * @return displayed group and text by name
     */
    private static Map<String, String> contributions(TabPane tabs) {
        tabs.getSelectionModel().select(1);
        var thanks = (ScrollPane) tabs.getTabs().get(1).getContent();
        var children = ((VBox) thanks.getContent()).getChildren();
        var result = new java.util.LinkedHashMap<String, String>();
        String group = "";
        for (int i = 0; i < children.size(); i++) {
            var node = children.get(i);
            if (node instanceof Label label && label.getStyleClass().contains("about-section")) {
                group = label.getText();
            } else if (node instanceof FlowPane header) {
                var name = ((Hyperlink) header.getChildren().getFirst()).getText();
                var text = ((Label) children.get(i + 1)).getText();
                check(result.put(name, group + "/" + text) == null, "Duplicate German credit " + name);
            }
        }
        return result;
    }

    /**
     * Rejects misplaced, missing and additional German rows.
     * @param rows independent source
     * @param actual grouped view
     */
    private static void compareGerman(List<String[]> rows, Map<String, String> actual) {
        var groups = Map.of("Application", "Bibliotheken und Eröffnungsdaten", "Runtime", "Laufzeit und Grafik",
                "Development", "Entwicklung und Tests", "Optional", "Optionale Dienste");
        var remaining = new java.util.HashMap<>(actual);
        for (var row : rows) {
            if (!row[1].equals("Project")) {
                check((groups.get(row[1]) + "/" + row[9]).equals(remaining.remove(row[2])), "de " + row[0]);
            }
        }
        check(remaining.isEmpty(), "Unexpected German rows " + remaining.keySet());
    }

    /**
     * Validates the diagnostic on deliberately corrupted copies.
     * @param expected required error
     * @param comparison mutated input check
     */
    private static void rejects(String expected, Runnable comparison) {
        try {
            comparison.run();
        } catch (AssertionError failure) {
            check(expected.equals(failure.getMessage()), "Wrong diagnostic " + failure);
            return;
        }
        throw new AssertionError("Undetected mutation " + expected);
    }

    /**
     * Checks each contribution and two independent negative controls.
     * @throws Exception on unreadable input
     */
    // verifies: ABOUT-04/G
    private void german() throws Exception {
        var rows = rows();
        var tabs = about();
        link(tabs, "Schachkurs");
        link(tabs, "Quellcode auf GitHub");
        var displayed = contributions(tabs);
        compareGerman(rows, displayed);
        var swap = new java.util.HashMap<>(displayed);
        String other = "Lichess Chess Openings";
        swap.put(other, swap.put("NeitzelLib", swap.get(other)));
        rejects("de library", () -> compareGerman(rows, swap));
        var moved = new java.util.HashMap<>(displayed);
        moved.put("OpenJFX", "Laufzeit und Grafik/" + displayed.get("OpenJFX").split("/", 2)[1]);
        rejects("de openjfx", () -> compareGerman(rows, moved));
    }

    /**
     * Checks OpenJFX navigation from a different selected original.
     * @throws Exception on missing document
     */
    // verifies: ABOUT-04/F
    private void firstOriginal() throws Exception {
        var row = rows().stream().filter(r -> "openjfx".equals(r[0])).findFirst().orElseThrow();
        var keys = row[6].split(",");
        check(keys.length > 1 && !keys[0].equals(keys[1]), "Need distinct originals");
        var tabs = about();
        tabs.getSelectionModel().select(2);
        var content = tabs.getTabs().get(2).getContent();
        var selector = (javafx.scene.control.ComboBox<?>) content.lookup("#license-selector");
        selector.getSelectionModel().select(selector.getItems().indexOf(keys[1]));
        check(keys[1].equals(selector.getValue()) && !keys[0].equals(selector.getItems().getFirst()), "Setup");
        tabs.getSelectionModel().select(1);
        var header = (FlowPane) link(tabs, row[2]).getParent();
        header.getChildren().stream().filter(n -> n instanceof Hyperlink h && row[5].equals(h.getText()))
                .map(Hyperlink.class::cast).findFirst().orElseThrow().fire();
        check(tabs.getSelectionModel().getSelectedIndex() == 2 && keys[0].equals(selector.getValue()), "Wrong original");
        var viewer = (TextArea) content.lookup("#license-text");
        try (var jar = new java.util.jar.JarFile(Path.of(Credits.class.getProtectionDomain().getCodeSource()
                .getLocation().toURI()).toFile())) {
            var entry = jar.getJarEntry("META-INF/" + keys[0]);
            String expected = new String(jar.getInputStream(entry).readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
            check(!viewer.isEditable() && expected.replace("\r\n", "\n").equals(viewer.getText()), "Original mismatch");
        }
    }

    /**
     * Configures an inert path with distinct markers.
     * @param executable synthetic path
     * @return test preferences
     */
    private static AppSettings external(Path executable) {
        var d = AppSettings.DEFAULT;
        return new AppSettings(d.level(), d.clock(), d.orientation(), d.theme(), d.notation(), d.reducedMotion(),
                d.book(), d.fathom(), d.tables(), Optional.of(executable), Map.of("PrivateKey", "PrivateValue"));
    }

    /**
     * Opens a fresh system tab with an optional analysis result.
     * @param settings external selection
     * @param finding optional synthetic report
     * @param hint expected private label fragment
     * @return open window
     * @throws Exception on unreadable input
     */
    private AboutWindow report(AppSettings settings, AnalysisViewModel.Finding finding, String hint) throws Exception {
        var window = new AboutWindow(stage, () -> settings, () -> finding, requests::add);
        window.show();
        var tabs = (TabPane) window.getScene().lookup(".tab-pane");
        tabs.getSelectionModel().select(3);
        waitFx(120);
        check(tabs.getTabs().get(3).getContent().lookupAll(".label").stream()
                .anyMatch(n -> n instanceof Label l && l.isVisible() && l.getText().startsWith("Nur hier sichtbar")
                        && l.getText().contains(hint)), "Private hint " + hint);
        return window;
    }

    /**
     * Checks both private hints against the complete shareable block.
     * @throws Exception on fixture or catalogue failure
     */
    // verifies: ABOUT-05/P
    private void privacy() throws Exception {
        var study = view.study();
        study.open(model.copyGame());
        var tags = Map.of("White", "PlayerAlpha", "Black", "PlayerBeta", "Event", "GameMarker");
        study.editTags(tags);
        study.open(study.document());
        check(study.document().tree().tags().entrySet().containsAll(tags.entrySet()), "Missing study tags");
        var settings = external(Path.of("/PathMarker/FileMarker"));
        model.configure(settings);
        check(model.settings().external().orElseThrow().toString().equals("/PathMarker/FileMarker")
                && "PrivateValue".equals(model.settings().options().get("PrivateKey")), "Settings missing");
        for (boolean found : List.of(false, true)) {
            var finding = found ? new AnalysisViewModel.Finding(null, null, null, "FindingMarker") : null;
            var window = report(model.settings(), finding, found ? "FindingMarker" : "FileMarker");
            var text = ((Label) window.getScene().lookup("#system-info")).getText();
            check(text.contains("NChess " + Credits.load().version()) && text.contains("Externe UCI-Engine ausgewählt"),
                    "Version or selection missing");
            for (String marker : List.of("PathMarker", "FileMarker", "PrivateKey", "PrivateValue",
                    "FindingMarker", "PlayerAlpha", "PlayerBeta", "GameMarker", study.document().id().toString())) {
                check(!text.contains(marker), "Leaked " + marker);
            }
            window.close();
        }
    }

    /**
     * Compares a new clipboard payload in the disposable X server.
     * @throws Exception if the report cannot be opened
     */
    // verifies: ABOUT-05/C
    private void clipboard() throws Exception {
        var window = report(external(Path.of("/private/CopyMarker")), null, "CopyMarker");
        var clipboard = javafx.scene.input.Clipboard.getSystemClipboard();
        var seed = new javafx.scene.input.ClipboardContent();
        seed.putString("previous");
        check(clipboard.setContent(seed) && "previous".equals(clipboard.getString()), "Clipboard setup");
        var before = ((Label) window.getScene().lookup("#system-info")).getText();
        var copy = (Button) window.getScene().lookup("#copy-system");
        copy.fire();
        waitFx(150);
        check(!before.isBlank() && !before.equals("previous") && before.equals(clipboard.getString())
                && !before.contains("CopyMarker") && !before.contains("Nur hier sichtbar")
                && !before.contains(copy.getText()), "Wrong clipboard text");
        check(window.getScene().getRoot().lookupAll(".label").stream()
                .anyMatch(n -> n instanceof Label l && l.isVisible() && "Systeminformationen kopiert".equals(l.getText())),
                "Missing success message");
        window.close();
    }

    /**
     * Includes positive controls, clipboard verification and delayed work after closing.
     * @throws Exception if a control or the copy fails
     */
    // verifies: ABOUT-05/N
    private void localCopy() throws Exception {
        controls();
        clipboard();
        waitFx(500);
        check(requests.isEmpty(), "Copy requested a browser");
    }

    /**
     * Checks every English generated row by its source name and URL.
     * @param rows independent source
     * @param notices complete Markdown input
     */
    private static void compareEnglish(List<String[]> rows, String notices) {
        var seen = new java.util.HashSet<String>();
        String group = "";
        for (String line : notices.lines().takeWhile(l -> !l.startsWith("<!-- End of generated credits")).toList()) {
            if (line.startsWith("### ")) {
                group = line.substring(4);
            } else if (line.startsWith("| [")) {
                var row = rows.stream().filter(r -> line.startsWith("| [" + r[2] + "](" + r[4] + ") | "))
                        .findFirst().orElseThrow(() -> new AssertionError("Unmatched English credit " + line));
                check(seen.add(row[0]) && row[1].equals(group) && line.contains(" | " + row[3] + " | " + row[8] + " | "),
                        "en " + row[0]);
            }
        }
        rows.forEach(row -> check(seen.contains(row[0]), "en " + row[0]));
    }

    /**
     * Correlates the two presentations and checks independent missing and stale rows.
     * @throws Exception on unreadable input
     */
    // verifies: ABOUT-06/S
    private void bilingual() throws Exception {
        var rows = rows();
        var tabs = about();
        for (var row : rows) {
            if ("Project".equals(row[1])) {
                var code = "code".equals(row[0]);
                link(tabs, code ? "Quellcode auf GitHub" : "Schachkurs").fire();
                check(requests.equals(List.of(row[4])), "de " + row[0]);
                requests.clear();
                link(tabs, (code ? "Software und technische Dokumentation" : "Lehrmaterial und Springer-Symbol")
                        + " · " + row[5]);
            }
        }
        var actual = contributions(tabs);
        compareGerman(rows, actual);
        for (var row : rows) {
            if (!"Project".equals(row[1])) {
                var thanks = (ScrollPane) tabs.getTabs().get(1).getContent();
                ((VBox) thanks.getContent()).getChildren().stream().filter(FlowPane.class::isInstance)
                        .map(n -> (Hyperlink) ((FlowPane) n).getChildren().getFirst())
                        .filter(h -> h.getText().equals(row[2])).findFirst().orElseThrow().fire();
                check(requests.equals(List.of(row[4])), "de " + row[0]);
                requests.clear();
            }
        }
        actual.remove("OpenJFX");
        rejects("de openjfx", () -> compareGerman(rows, actual));
        var notices = Files.readString(Path.of("THIRD-PARTY-NOTICES.md"));
        compareEnglish(rows, notices);
        var text = rows.stream().filter(row -> row[0].equals("openjfx")).findFirst().orElseThrow()[8];
        rejects("en openjfx", () -> compareEnglish(rows, notices.replace(text, "stale")));
        german();
    }

    /**
     * Finds a replay action by its stable suffix.
     * @param action replay control
     * @return displayed button
     */
    Button button(String action) {
        return (Button) view.lookup("#review-" + action);
    }

    /**
     * Locates the real board shared by game and study.
     * @return displayed board
     */
    ChessBoard board() {
        return (ChessBoard) view.lookup(".chess-board");
    }

    /**
     * Records displayed positions at the time each move is played.
     * @param setup initial game
     * @param moves legal moves
     * @return all positions including the root
     */
    List<Position> line(GameSetup setup, String... moves) {
        model.start(setup);
        var positions = new ArrayList<Position>();
        positions.add(setup.start());
        for (String token : moves) {
            model.play(UciMove.parse(token));
            positions.add(board().getPosition());
        }
        check(model.plyCount() == moves.length, "Incomplete line");
        return positions;
    }

    /**
     * Builds an unfinished game with both players local.
     * @return root and four successive boards
     */
    List<Position> four() {
        return line(GameSetup.DEFAULT, "e2e4", "e7e5", "g1f3", "b8c6");
    }

    /**
     * Checks the cursor and independently recorded board.
     * @param ply review index or minus one for live
     * @param expected recorded position
     */
    void at(int ply, Position expected) {
        check(model.reviewProperty().get() == ply && board().getPosition().equals(expected),
                "Expected " + ply + ", observed " + model.reviewProperty().get());
    }

    /** Verifies the two initial boards and their intact game lines. */
    // verifies: REPLAY-01/S
    private void startPosition() {
        for (boolean custom : List.of(true, false)) {
            var positions = custom ? line(new GameSetup(Fen.parse("4k3/8/8/8/8/8/8/4K2R b K - 0 42"),
                    Optional.empty(), GameSetup.Level.BEGINNER), "e8d7", "e1g1", "d7c6") : four();
            var moves = model.copyGame().played().orElseThrow().moves();
            model.browse(2);
            at(2, positions.get(2));
            button("start").fire();
            at(0, positions.getFirst());
            button("live").fire();
            at(-1, positions.getLast());
            check(moves.equals(model.copyGame().played().orElseThrow().moves()), "Changed line");
        }
    }

    /** Checks every intermediate position, then verifies the live endpoint. */
    // verifies: REPLAY-01/A
    private void arrows() {
        var positions = four();
        var moves = model.copyGame().played().orElseThrow().moves();
        model.browse(3);
        at(3, positions.get(3));
        for (int target : List.of(2, 1, 2, 3)) {
            button(target < model.displayedPly() ? "back" : "next").fire();
            at(target, positions.get(target));
        }
        button("live").fire();
        at(-1, positions.getLast());
        check(moves.equals(model.copyGame().played().orElseThrow().moves()), "Changed line");
    }

    /**
     * Waits for a specific event while servicing FX callbacks.
     * @param condition expected state
     * @param timeout maximum wait in milliseconds
     */
    static void await(java.util.function.BooleanSupplier condition, int timeout) {
        long end = System.nanoTime() + timeout * 1_000_000L;
        while (!condition.getAsBoolean()) {
            check(System.nanoTime() < end, "Timed out after " + timeout + " ms");
            waitFx(20);
        }
    }

    /**
     * Holds a synthetic UCI response until review owns the board.
     * @throws Exception on test engine setup failure
     */
    // verifies: REPLAY-02/E
    private void reply() throws Exception {
        var dir = Files.createTempDirectory("opponent");
        var engine = dir.resolve("reply");
        Files.writeString(engine, """
                #!/bin/sh
                cd "$(dirname "$0")" || exit 1
                while read -r line; do
                    case "$line" in
                        uci) echo 'id name Synthetic'; echo uciok ;;
                        isready) echo readyok ;;
                        go*) touch waiting
                             while [ ! -f release ]; do sleep 0.01; done
                             echo 'bestmove c7c5' ;;
                        quit) exit ;;
                    esac
                done
                """);
        check(engine.toFile().setExecutable(true), "Engine permissions");
        model.configure(external(engine));
        model.start(new GameSetup(Position.initial(), Optional.of(Side.WHITE), GameSetup.Level.BEGINNER));
        var human = UciMove.parse("e2e4");
        var response = UciMove.parse("c7c5");
        model.play(human);
        await(() -> Files.exists(dir.resolve("waiting")), 3000);
        check(model.plyCount() == 1, "Reply not held");
        button("start").fire();
        at(0, Position.initial());
        Files.createFile(dir.resolve("release"));
        await(() -> model.plyCount() == 2, 4000);
        waitFx(250);
        check(model.computerStatusProperty().get().contains("Externe Engine") && !board().isEditable()
                && model.copyGame().played().orElseThrow().moves().equals(List.of(human, response)), "Reply mismatch");
        at(0, Position.initial());
        button("live").fire();
        at(-1, de.neitzel.chess.ChessRules.play(de.neitzel.chess.ChessRules.play(Position.initial(), human), response));
    }

    /** Checks playback availability before a move, after it and on reset. */
    // verifies: REPLAY-03/E
    private void empty() {
        var play = button("play");
        for (int i = 0; i < 2; i++) {
            model.start(GameSetup.DEFAULT);
            check(play.isDisabled() && "Abspielen".equals(play.getText()), "Empty game");
            play.fire();
            at(-1, Position.initial());
            check("Abspielen".equals(play.getText()), "Started without moves");
            if (i == 0) {
                model.play(UciMove.parse("e2e4"));
                check(!play.isDisabled(), "First move did not enable play");
                play.fire();
                at(0, Position.initial());
                check("Pause".equals(play.getText()), "No playback");
            }
        }
        waitFx(1150);
        at(-1, Position.initial());
    }

    /**
     * Selects a displayed replay interval.
     * @param caption localized choice
     */
    void speed(String caption) {
        var speeds = (javafx.scene.control.ChoiceBox<?>) view.lookup("#review-speed");
        speeds.getSelectionModel().select(speeds.getItems().indexOf(caption));
        check(caption.equals(speeds.getValue()), "Missing speed " + caption);
    }

    /** Measures each tick independently, allowing 50 ms early and 350 ms late. */
    // verifies: REPLAY-03/T
    private void intervals() {
        var positions = four();
        speed("0,5 s");
        button("play").fire();
        at(0, positions.getFirst());
        var times = new ArrayList<Long>();
        var plies = new ArrayList<Integer>();
        times.add(System.nanoTime());
        var listener = model.reviewProperty().subscribe((old, value) -> {
            times.add(System.nanoTime());
            plies.add(value.intValue());
        });
        try {
            for (int i = 1; i <= 3; i++) {
                int expected = i;
                await(() -> plies.size() >= expected, 1000);
                at(i, positions.get(i));
                long ms = (times.get(i) - times.get(i - 1)) / 1_000_000;
                System.out.println("Ply " + i + " after " + ms + " ms");
                check(ms >= 450 && ms <= 850, "Interval " + ms);
            }
            check(plies.equals(List.of(1, 2, 3)), "Unexpected transitions " + plies);
        } finally {
            listener.unsubscribe();
        }
    }

    /** Separates the superseded and replacement deadlines using a monotonic clock. */
    // verifies: REPLAY-03/V
    private void reschedule() {
        var positions = four();
        speed("1 s");
        button("play").fire();
        var times = new ArrayList<Long>();
        var listener = model.reviewProperty().subscribe((old, next) -> times.add(System.nanoTime()));
        try {
            waitFx(350);
            long changed = System.nanoTime();
            speed("2 s");
            for (int delay : List.of(0, 800, 950)) {
                if (delay > 0) {
                    waitFx(delay);
                }
                at(0, positions.getFirst());
                check(times.isEmpty() && "Pause".equals(button("play").getText()), "Old delay survived");
            }
            await(() -> !times.isEmpty(), 900);
            long ms = (times.getFirst() - changed) / 1_000_000;
            System.out.println("Replacement delay " + ms + " ms");
            check(ms >= 1950 && ms <= 2350, "Replacement deadline");
            at(1, positions.get(1));
            waitFx(1450);
            check(times.size() == 1, "Duplicate tick");
            at(1, positions.get(1));
        } finally {
            listener.unsubscribe();
        }
    }

    /**
     * Starts half-second playback and waits for the first automatic step.
     * @return independently recorded positions
     */
    List<Position> active() {
        var positions = four();
        speed("0,5 s");
        button("play").fire();
        await(() -> model.displayedPly() == 1, 2000);
        at(1, positions.get(1));
        check("Pause".equals(button("play").getText()), "Inactive control");
        return positions;
    }

    /** Establishes progress without any interruption. */
    void uninterrupted() {
        var control = active();
        await(() -> model.displayedPly() == 2, 1500);
        at(2, control.get(2));
        button("play").fire();
    }

    /**
     * Checks both the stopped state and the displayed position.
     * @param ply expected cursor
     * @param position expected board
     */
    void stopped(int ply, Position position) {
        at(ply, position);
        check("Abspielen".equals(button("play").getText()), "Still playing");
    }

    /** Adds a real personal ring while playback is advancing. */
    // verifies: REPLAY-04/D
    private void drawing() {
        uninterrupted();
        var positions = active();
        check(board().drawingsProperty().get().markedSquares().isEmpty(), "Nonempty fixture");
        board().fireEvent(new javafx.scene.input.KeyEvent(javafx.scene.input.KeyEvent.KEY_PRESSED, "", "",
                javafx.scene.input.KeyCode.M, false, false, false, false));
        stopped(1, positions.get(1));
        check(board().drawingsProperty().get().markedSquares().size() == 1
                && board().lookupAll(".chess-ring").stream().anyMatch(javafx.scene.Node::isVisible), "Missing ring");
        waitFx(1100);
        stopped(1, positions.get(1));
    }

    /**
     * Selects an inspector and checks that it became active.
     * @param index desired tab
     */
    void tab(int index) {
        var inspector = (TabPane) view.lookup(".tab-pane");
        inspector.getSelectionModel().select(index);
        check(inspector.getSelectionModel().getSelectedIndex() == index, "Tab change failed");
    }

    /** Observes the hidden cursor as well as the board after returning. */
    // verifies: REPLAY-04/T
    private void leaveNotation() {
        uninterrupted();
        var positions = active();
        var play = button("play");
        tab(1);
        for (int i = 0; i < 2; i++) {
            check(model.reviewProperty().get() == 1 && "Abspielen".equals(play.getText()), "Hidden playback");
            waitFx(550);
        }
        check(model.reviewProperty().get() == 1, "Hidden tick");
        tab(0);
        stopped(1, positions.get(1));
        waitFx(650);
        stopped(1, positions.get(1));
    }

    /** Submits by action, without the independent focus handler. */
    // verifies: REPLAY-05/P
    private void invalidJump() {
        for (String invalid : List.of("bad", "99...")) {
            var positions = active();
            var moves = model.copyGame().played().orElseThrow().moves();
            var jump = (javafx.scene.control.TextField) view.lookup("#review-jump");
            jump.setText(invalid);
            check(!jump.isFocused() && "Pause".equals(button("play").getText()), "Unexpected focus stop");
            jump.fireEvent(new javafx.event.ActionEvent());
            check(jump.getPseudoClassStates().contains(javafx.css.PseudoClass.getPseudoClass("invalid")), invalid);
            stopped(1, positions.get(1));
            check(moves.equals(model.copyGame().played().orElseThrow().moves()), "Changed immediately");
            waitFx(750);
            stopped(1, positions.get(1));
            check(moves.equals(model.copyGame().played().orElseThrow().moves()), "Changed after delay");
            jump.setText("1...");
            jump.fireEvent(new javafx.event.ActionEvent());
            stopped(2, positions.get(2));
        }
    }

    /**
     * Verifies an unfinished game returns to live tracking and accepts the next move.
     * @param positions recorded line
     */
    void verifyLive(List<Position> positions) {
        stopped(-1, positions.getLast());
        check(model.inProgressProperty().get() && model.plyCount() == 4, "Not an unfinished game");
        var next = UciMove.parse("f1b5");
        model.play(next);
        check(model.plyCount() == 5 && model.copyGame().played().orElseThrow().moves().getLast().equals(next),
                "Next move not accepted");
        stopped(-1, de.neitzel.chess.ChessRules.play(positions.getLast(), next));
    }

    /** Observes automatic return and rejects extra cursor changes. */
    // verifies: REPLAY-06/A
    private void automatic() {
        var positions = four();
        speed("0,5 s");
        model.browse(3);
        var transitions = new ArrayList<Integer>();
        var listener = model.reviewProperty().subscribe((old, value) -> transitions.add(value.intValue()));
        try {
            button("play").fire();
            at(3, positions.get(3));
            await(() -> model.reviewProperty().get() == -1, 1500);
            stopped(-1, positions.getLast());
            waitFx(700);
            check(transitions.equals(List.of(-1)), "Unexpected transitions " + transitions);
            verifyLive(positions);
        } finally {
            listener.unsubscribe();
        }
    }

    /** Checks manual return against the complete line and the next legal move. */
    // verifies: REPLAY-06/M
    private void manual() {
        var positions = active();
        var score = model.copyGame().played().orElseThrow();
        check(!positions.getLast().equals(board().getPosition()), "Indistinguishable positions");
        button("live").fire();
        stopped(-1, positions.getLast());
        waitFx(700);
        var after = model.copyGame().played().orElseThrow();
        check(score.moves().equals(after.moves()) && score.outcome().equals(after.outcome()), "Score changed");
        verifyLive(positions);
    }

    /** Compares both paused clocks immediately and after each exit. */
    // verifies: REPLAY-06/C
    private void clocks() {
        var clock = new GameClock.Settings(java.time.Duration.ofMinutes(5), java.time.Duration.ZERO);
        for (boolean manual : List.of(false, true)) {
            var positions = line(new GameSetup(Position.initial(), Optional.empty(), GameSetup.Level.BEGINNER, clock),
                    "e2e4", "e7e5", "g1f3", "b8c6");
            var running = model.clockProperty().get();
            speed("0,5 s");
            button("play").fire();
            await(() -> model.displayedPly() == 1, 1500);
            model.sampleClocks();
            check(model.clockProperty().get().white().compareTo(running.white()) < 0, "Clock control");
            ((Button) view.lookup(".chess-clocks").lookup(".button")).fire();
            var paused = model.clockProperty().get();
            check(!paused.running() && "Pause".equals(button("play").getText()), "Clock pause");
            if (manual) {
                button("live").fire();
            } else {
                await(() -> model.reviewProperty().get() == -1, 3000);
            }
            for (int i = 0; i < 2; i++) {
                if (i > 0) {
                    waitFx(700);
                }
                model.sampleClocks();
                var current = model.clockProperty().get();
                stopped(-1, positions.getLast());
                check(model.inProgressProperty().get() && !current.running()
                        && paused.white().equals(current.white()) && paused.black().equals(current.black()),
                        "Paused clocks changed, manual=" + manual);
            }
        }
    }

    /**
     * Finds a single enabled command by caption.
     * @param root container
     * @param caption expected command
     * @return matching button
     */
    static Button command(javafx.scene.Parent root, String caption) {
        return root.lookupAll(".button").stream().filter(n -> n instanceof Button b && caption.equals(b.getText()))
                .map(Button.class::cast).findFirst().orElseThrow(() -> new AssertionError(caption));
    }

    /** Compares the rendered ring, shafts, arrowheads and recorded engine endpoints. */
    // verifies: BOARD-03/A
    private void layers() {
        tab(2);
        var board = board();
        command(view, "Stellung").fire();
        await(() -> board.getMarkings().arrows().size() == 1, 6000);
        var arrow = board.getMarkings().arrows().getFirst();
        var position = board.getPosition();
        var cursor = view.study().selectionProperty().get();
        board.requestFocus();
        waitFx(120);
        check(board.isFocused(), "No board focus");
        for (var key : List.of(KeyCode.HOME, KeyCode.M, KeyCode.RIGHT, KeyCode.A, KeyCode.RIGHT, KeyCode.A)) {
            board.fireEvent(new KeyEvent(KeyEvent.KEY_PRESSED, "", "", key, false, false, false, false));
        }
        var sketch = board.drawingsProperty().get();
        check(sketch.markedSquares().size() == 1 && sketch.arrows().size() == 1
                && board.lookupAll(".chess-ring").stream().anyMatch(javafx.scene.Node::isVisible)
                && board.lookupAll(".chess-arrow-shaft").size() == 2
                && board.lookupAll(".chess-arrow-tip").size() == 2, "Both layers required");
        board.fireEvent(new KeyEvent(KeyEvent.KEY_PRESSED, "", "", KeyCode.DELETE, false, false, false, false));
        waitFx(120);
        check(board.drawingsProperty().get().markedSquares().isEmpty() && board.drawingsProperty().get().arrows().isEmpty()
                && board.lookupAll(".chess-ring").stream().noneMatch(javafx.scene.Node::isVisible), "Personal marks");
        var shafts = board.lookupAll(".chess-arrow-shaft");
        String label = arrow.from().notation() + " to " + arrow.to().notation() + ", Enginevorschlag";
        check(board.getMarkings().arrows().equals(List.of(arrow)) && shafts.size() == 1
                && board.lookupAll(".chess-arrow-tip").size() == 1 && shafts.iterator().next().isVisible()
                && label.equals(shafts.iterator().next().getParent().getAccessibleText()), "Engine arrow lost");
        check(position.equals(board.getPosition()) && cursor.equals(view.study().selectionProperty().get()), "Study changed");
        System.out.println(label + ", one shaft and tip, no rings");
    }

    /**
     * Activates a named file menu command.
     * @param caption localized command
     */
    void fileAction(String caption) {
        var menu = ((MenuBar) view.lookup("#main-menu")).getMenus().getFirst();
        check("Datei".equals(menu.getText()), "Wrong menu");
        menu.getItems().stream().filter(item -> caption.equals(item.getText())).findFirst().orElseThrow().fire();
    }

    /** Checks all six fields across two tab switches on a disposable clipboard. */
    // verifies: FEN-02/A
    private void fen() {
        var live = four().getLast();
        var moves = model.copyGame().played().orElseThrow().moves();
        tab(1);
        var study = view.study();
        study.play(UciMove.parse("d2d4"));
        var cursor = study.selectionProperty().get();
        var variation = de.neitzel.chess.ChessRules.play(Position.initial(), UciMove.parse("d2d4"));
        check(cursor.node().id() != 0 && !variation.equals(live), "Need different positions");
        var clipboard = javafx.scene.input.Clipboard.getSystemClipboard();
        for (int index : List.of(1, 0, 1)) {
            tab(index);
            var position = index == 0 ? live : variation;
            var expected = Fen.format(position);
            var seed = new javafx.scene.input.ClipboardContent();
            seed.putString("previous");
            check(clipboard.setContent(seed) && "previous".equals(clipboard.getString()), "Sentinel");
            fileAction("FEN kopieren");
            check(expected.split(" ").length == 6 && expected.equals(clipboard.getString()), "Wrong FEN");
            check(position.equals(board().getPosition()) && cursor.equals(study.selectionProperty().get())
                    && moves.equals(model.copyGame().played().orElseThrow().moves()), "Copy changed state");
        }
    }

    /**
     * Observes a modal dialog without blocking the application thread.
     * @param title expected stage title
     * @param action driver for the shown dialog
     * @return completion handle for assertions
     */
    static FutureTask<Void> dialog(String title, java.util.function.Consumer<Stage> action) {
        var task = new FutureTask<Void>(() -> {
            var window = Window.getWindows().stream().filter(w -> w instanceof Stage s && title.equals(s.getTitle()))
                    .map(Stage.class::cast).findFirst().orElseThrow();
            try {
                action.accept(window);
            } finally {
                if (window.isShowing()) {
                    window.hide();
                }
            }
            return null;
        });
        javafx.collections.ListChangeListener<Window> listener = change -> {
            while (change.next()) {
                for (var window : change.getAddedSubList()) {
                    if (window instanceof Stage s && title.equals(s.getTitle())) {
                        Platform.runLater(task);
                    }
                }
            }
        };
        Window.getWindows().addListener(listener);
        return task;
    }

    /**
     * Holds the archive worker while making an edit, with an unedited control.
     * @throws Exception on test synchronization or import failure
     */
    // verifies: PGN-02/A
    private void lateImport() throws Exception {
        tab(1);
        var study = view.study();
        study.play(UciMove.parse("d2d4"));
        var content = new javafx.scene.input.ClipboardContent();
        content.putString("[Event \"Synthetic\"]\n[Result \"*\"]\n\n1. e4 e5 *\n");
        check(javafx.scene.input.Clipboard.getSystemClipboard().setContent(content), "PGN clipboard");
        var messages = new ArrayList<String>();
        var opened = new ArrayList<VariationTree>();
        try (var files = new ArchiveActions(study, Files.createTempDirectory("pgn"), () -> stage, messages::add, false)) {
            var field = ArchiveActions.class.getDeclaredField("worker");
            field.setAccessible(true);
            var worker = (java.util.concurrent.ExecutorService) field.get(files);
            var gate = new java.util.concurrent.CountDownLatch(1);
            worker.submit(() -> gate.await(5, TimeUnit.SECONDS));
            var revision = study.selectionProperty().get().revision();
            var select = dialog("PGN importieren", dialog -> command(dialog.getScene().getRoot(), "Öffnen").fire());
            files.importPgn(true, opened::add);
            study.annotate(new NodeAnnotations(List.of(), List.of("Retain me"), List.of()));
            var cursor = study.selectionProperty().get();
            var tree = Pgn.format(study.document().tree());
            check(cursor.revision() > revision && tree.contains("Retain me"), "Edit missing");
            gate.countDown();
            await(() -> !messages.isEmpty() || select.isDone(), 4000);
            check(messages.equals(List.of("Die Analyse wurde während des Imports bearbeitet."))
                    && opened.isEmpty() && !select.isDone() && cursor.equals(study.selectionProperty().get())
                    && tree.equals(Pgn.format(study.document().tree())), "Late import changed study");
            files.importPgn(true, opened::add);
            await(() -> !opened.isEmpty() || select.isDone(), 4000);
            select.get(1, TimeUnit.SECONDS);
            await(() -> !opened.isEmpty(), 1000);
            check(opened.size() == 1, "Import count");
            var imported = opened.getFirst();
            var first = imported.node(imported.node(VariationTree.ROOT).children().getFirst());
            var second = imported.node(first.children().getFirst());
            check(first.move().orElseThrow().equals(UciMove.parse("e2e4"))
                    && second.move().orElseThrow().equals(UciMove.parse("e7e5"))
                    && second.children().isEmpty(), "Unexpected imported moves");
        }
    }

    /**
     * Searches the selected disposable collection through the dialog controls.
     * @param window modal search window
     * @param expected number of hits
     */
    private static void search(Stage window, int expected) {
        var root = window.getScene().getRoot();
        var consent = root.lookupAll(".check-box").stream().map(javafx.scene.control.CheckBox.class::cast)
                .filter(box -> box.getText().startsWith("Ich darf")).findFirst().orElseThrow();
        await(() -> !consent.isDisabled(), 2000);
        consent.fire();
        command(root, "Suchen …").fire();
        var hits = (javafx.scene.control.ListView<?>) root.lookup(".list-view");
        await(() -> !consent.isDisabled() && root.lookupAll(".label").stream().anyMatch(n -> n instanceof Label l
                && l.getText().equals(expected + " Treffer in den Hauptvarianten.")), 5000);
        check(hits.getItems().size() == expected, "Search result count");
    }

    /**
     * Opens one non-root hit through the real search dialog.
     * @param data application data
     * @param category comparison or reference
     * @param position target
     * @return returned document
     * @throws Exception on search failure
     */
    private GameDocument find(Path data, int category, Position position) throws Exception {
        var driver = dialog("Stellung und Struktur suchen", window -> {
            var root = window.getScene().getRoot();
            var choice = root.lookupAll(".choice-box").stream().map(n -> (javafx.scene.control.ChoiceBox<?>) n)
                    .filter(c -> c.getItems().contains("Eigenes Archiv")).findFirst().orElseThrow();
            choice.getSelectionModel().select(category);
            search(window, 1);
            command(root, "Treffer öffnen").fire();
        });
        var result = SearchDialog.open(stage, data, position);
        driver.get(1, TimeUnit.SECONDS);
        return result.orElseThrow();
    }

    /**
     * Compares two independent opens with the unchanged authorized original.
     * @throws Exception on document or search errors
     */
    // verifies: FIND-01/A
    private void identities() throws Exception {
        var positions = four();
        var original = model.copyGame(1);
        var data = Files.createTempDirectory("search");
        var directory = Files.createDirectory(data.resolve("authorized"));
        var file = directory.resolve("synthetic.nchess");
        GameDocuments.write(file, original);
        var bytes = Files.readAllBytes(file);
        ChooserFixture.selected = directory.toFile();
        for (int category : List.of(1, 2)) {
            var first = find(data, category, positions.get(1));
            view.study().open(first);
            view.study().editTags(Map.of("Event", "Local edit"));
            check(view.study().document().tree().tags().containsValue("Local edit"), "Edit missing");
            var second = find(data, category, positions.get(1));
            check(!first.id().equals(second.id()), "Copies share identity");
            for (var copy : List.of(first, second)) {
                check(!original.id().equals(copy.id()) && copy.tree().node(copy.cursor()).position().equals(positions.get(1))
                        && Pgn.format(copy.tree()).equals(Pgn.format(original.tree())), "Copy mismatch");
            }
            check(java.util.Arrays.equals(bytes, Files.readAllBytes(file))
                    && GameDocuments.read(file).id().equals(original.id()), "Changed source");
        }
        check(ChooserFixture.calls == 4, "Expected four directory selections");
    }

    /**
     * Replaces the selected file and requires recovery through a new valid search.
     * @throws Exception on unexpected search or filesystem failure
     */
    // verifies: FIND-02/A
    private void staleHit() throws Exception {
        var positions = four();
        var original = model.copyGame(1);
        model.start(GameSetup.DEFAULT);
        var replacement = model.copyGame();
        var study = view.study();
        study.open(original);
        study.annotate(new NodeAnnotations(List.of(), List.of("pending"), List.of()));
        var cursor = study.selectionProperty().get();
        var id = study.document().id();
        var tree = Pgn.format(study.document().tree());
        var data = Files.createTempDirectory("stale");
        var file = Files.createDirectory(data.resolve("archive")).resolve("game.nchess");
        GameDocuments.write(file, original);
        var driver = dialog("Stellung und Struktur suchen", window -> {
            var root = window.getScene().getRoot();
            try {
                search(window, 1);
                var open = command(root, "Treffer öffnen");
                check(!open.isDisabled(), "No selected hit");
                GameDocuments.write(file, replacement);
                open.fire();
                check(window.isShowing() && root.lookupAll(".label").stream().anyMatch(n -> n instanceof Label l
                        && "Treffer nicht mehr aktuell. Bitte neu suchen.".equals(l.getText())), "Stale hit accepted");
                check(study.edited() && cursor.equals(study.selectionProperty().get()) && id.equals(study.document().id())
                        && tree.equals(Pgn.format(study.document().tree())), "Lost pending edit");
                search(window, 0);
                GameDocuments.write(file, original);
                search(window, 1);
                open.fire();
            } catch (java.io.IOException error) {
                throw new AssertionError(error);
            }
        });
        var result = SearchDialog.open(stage, data, positions.get(1));
        driver.get(1, TimeUnit.SECONDS);
        check(result.orElseThrow().id().equals(original.id()), "Recovery open");
    }

    /**
     * Checks a modal checkpoint error, including the absence of an alert on cancellation.
     * @param save whether to invoke Save
     * @param file chooser result or null
     * @param fails whether one owned error is expected
     */
    private void checkpoint(boolean save, Path file, boolean fails) {
        ChooserFixture.selected = file == null ? null : file.toFile();
        int calls = ChooserFixture.calls;
        var errors = new ArrayList<String>();
        javafx.collections.ListChangeListener<Window> listener = change -> {
            while (change.next()) {
                for (var window : change.getAddedSubList()) {
                    if (window instanceof Stage child) {
                        Platform.runLater(() -> {
                            if (child.getOwner() == stage && child.getScene().getRoot() instanceof javafx.scene.control.DialogPane pane
                                    && pane.getStyleClass().contains("error") && pane.getContentText() != null
                                    && !pane.getContentText().isBlank()) {
                                errors.add(pane.getHeaderText());
                            } else {
                                errors.add("Unexpected dialog");
                            }
                            child.hide();
                        });
                    }
                }
            }
        };
        Window.getWindows().addListener(listener);
        try {
            fileAction(save ? "Spielstand speichern" : "Spielstand öffnen");
            waitFx(120);
        } finally {
            Window.getWindows().removeListener(listener);
        }
        check(ChooserFixture.calls == calls + 1, "Chooser not reached");
        String expected = save ? "Spielstand konnte nicht gespeichert werden" : "Spielstand konnte nicht geöffnet werden";
        check(errors.equals(fails ? List.of(expected) : List.of()), "Unexpected errors " + errors);
    }

    /** Starts a paused game at an intermediate review position. */
    private void pausedGame() {
        var clock = new GameClock.Settings(java.time.Duration.ofMinutes(5), java.time.Duration.ZERO);
        line(new GameSetup(Position.initial(), Optional.empty(), GameSetup.Level.BEGINNER, clock), "d2d4", "d7d5");
        model.togglePause();
        model.browse(1);
        check(!model.clockProperty().get().running(), "Expected paused clocks");
    }

    /**
     * Captures the independent parts of the visible and live game.
     * @return board, cursor, moves, result and clocks
     */
    private List<?> state() {
        model.sampleClocks();
        return List.of(board().getPosition(), model.reviewProperty().get(), model.copyGame().played().orElseThrow(),
                model.clockProperty().get());
    }

    /**
     * Exercises two corrupt inputs, cancellation and an intact checkpoint.
     * @throws Exception on fixture failure
     */
    // verifies: SAVE-02/A
    private void opening() throws Exception {
        var dir = Files.createTempDirectory("open");
        var good = dir.resolve("valid.nchess-state");
        var positions = four();
        model.saveCheckpoint(good);
        String valid = Files.readString(good);
        pausedGame();
        var before = state();
        for (String invalid : List.of(valid.replace("schema=2", "schema=99"), valid.replace("e2e4", "e2e5"))) {
            check(!valid.equals(invalid), "Mutation missing");
            checkpoint(false, Files.writeString(dir.resolve("bad.nchess-state"), invalid), true);
            check(before.equals(state()), "Failed open changed game");
        }
        checkpoint(false, null, false);
        check(before.equals(state()), "Cancellation changed game");
        checkpoint(false, good, false);
        at(-1, positions.getLast());
        check(model.plyCount() == 4, "Intact control not opened");
    }

    /**
     * Forces real replacement failure by targeting a nonempty directory.
     * @throws Exception on setup or verification failure
     */
    // verifies: SAVE-03/A
    private void saving() throws Exception {
        var dir = Files.createTempDirectory("save");
        var target = Files.createDirectory(dir.resolve("existing"));
        var sentinel = Files.writeString(target.resolve("sentinel"), "retained");
        System.out.println("Filesystem " + Files.getFileStore(dir).type());
        pausedGame();
        var before = state();
        checkpoint(true, target, true);
        check(Files.isDirectory(target) && "retained".equals(Files.readString(sentinel))
                && before.equals(state()), "Failed save changed game or destination");
        checkpoint(true, null, false);
        check(before.equals(state()), "Cancellation changed game");
        var good = dir.resolve("new.nchess-state");
        checkpoint(true, good, false);
        check(GameCheckpoint.read(good).moves().equals(model.copyGame().played().orElseThrow().moves()),
                "New checkpoint unreadable");
    }
}
